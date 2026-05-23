import pymysql
import uuid
import os
import shutil
import logging
import urllib.parse
from minio import Minio
from minio.error import S3Error
from icrawler.builtin import BingImageCrawler

# ================= 配置区域 =================
DB_CONFIG = {
    "host": "127.0.0.1",
    "port": 3306,
    "user": "root",
    "password": "123456",
    "db": "smart_recipe_db",
    "charset": "utf8mb4"
}

MINIO_CONFIG = {
    "endpoint": "127.0.0.1:9000",
    "access_key": "admin",
    "secret_key": "admin123",
    "secure": False,
    "bucket_name": "recipe-images"
}

TEMP_DIR = "temp_images"  # 临时存放路径
# ===========================================

logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
logger = logging.getLogger(__name__)


def main():
    # 1. 初始化 MinIO
    minio_client = Minio(
        MINIO_CONFIG["endpoint"],
        access_key=MINIO_CONFIG["access_key"],
        secret_key=MINIO_CONFIG["secret_key"],
        secure=MINIO_CONFIG["secure"]
    )
    if not minio_client.bucket_exists(MINIO_CONFIG["bucket_name"]):
        minio_client.make_bucket(MINIO_CONFIG["bucket_name"])
        # 设置公开访问
        policy = '{"Version":"2012-10-17","Statement":[{"Action":["s3:GetObject"],"Effect":"Allow","Principal":{"AWS":["*"]},"Resource":["arn:aws:s3:::' + \
                 MINIO_CONFIG["bucket_name"] + '/*"]}]}'
        minio_client.set_bucket_policy(MINIO_CONFIG["bucket_name"], policy)

    # 2. 连接数据库
    conn = pymysql.connect(**DB_CONFIG)
    cursor = conn.cursor(pymysql.cursors.DictCursor)

    try:
        # 查询所有食谱（包括有URL和没有URL的）
        cursor.execute("SELECT id, recipe_name, cover_url FROM recipe")
        recipes = cursor.fetchall()
        logger.info(f"✅ 获取到 {len(recipes)} 个食谱，开始智能校验...")

        for recipe in recipes:
            r_id = recipe['id']
            r_name = recipe['recipe_name']
            cover_url = recipe['cover_url']

            needs_crawl = False
            object_name = ""

            # 判断逻辑：如果没有URL，或者URL对应的文件在MinIO中不存在，则需要爬取
            if not cover_url:
                needs_crawl = True
                object_name = f"{uuid.uuid4().hex}.jpg"  # 新分配一个文件名
            else:
                # 从已有的URL中提取 object_name
                parsed_url = urllib.parse.urlparse(cover_url)
                object_name = parsed_url.path.replace(f"/{MINIO_CONFIG['bucket_name']}/", "").lstrip('/')
                try:
                    # 检查实体文件是否存在
                    minio_client.stat_object(MINIO_CONFIG["bucket_name"], object_name)
                except S3Error as e:
                    if e.code == 'NoSuchKey':
                        needs_crawl = True  # 文件不存在，需要爬取补全

            # 如果需要爬取图片
            if needs_crawl:
                logger.warning(f"🔴 [缺失] 正在为 {r_name} 搜寻图片...")

                # 清理并创建临时文件夹
                if os.path.exists(TEMP_DIR):
                    shutil.rmtree(TEMP_DIR)
                os.makedirs(TEMP_DIR)

                # 3. 使用 Bing 爬虫搜一张图
                bing_crawler = BingImageCrawler(storage={'root_dir': TEMP_DIR}, log_level=logging.ERROR)
                bing_crawler.crawl(keyword=f"{r_name} 高清 美食", max_num=1)

                # 4. 检查是否下载成功
                files = os.listdir(TEMP_DIR)
                if not files:
                    logger.error(f"❌ 未搜到图片: {r_name}")
                    continue

                local_file_path = os.path.join(TEMP_DIR, files[0])

                # 5. 上传到 MinIO
                try:
                    minio_client.fput_object(
                        MINIO_CONFIG["bucket_name"],
                        object_name,
                        local_file_path,
                        content_type='image/jpeg'
                    )

                    # 6. 如果本来没有URL，需要更新数据库
                    final_url = f"http://{MINIO_CONFIG['endpoint']}/{MINIO_CONFIG['bucket_name']}/{object_name}"
                    if not cover_url:
                        cursor.execute("UPDATE recipe SET cover_url = %s WHERE id = %s", (final_url, r_id))
                        conn.commit()

                    logger.info(f"✅ 成功修复图片: {r_name} -> {final_url}")
                except Exception as e:
                    logger.error(f"上传失败 {r_name}: {e}")

    finally:
        # 清理临时目录
        if os.path.exists(TEMP_DIR):
            shutil.rmtree(TEMP_DIR)
        cursor.close()
        conn.close()


if __name__ == "__main__":
    main()