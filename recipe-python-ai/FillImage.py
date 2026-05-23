import pymysql
import uuid
import os
import shutil
import logging
from minio import Minio
from icrawler.builtin import BingImageCrawler

# ================= 配置区域 =================
DB_CONFIG = {
    "host": "localhost",
    "port": 3306,
    "user": "root",
    "password": "123456",
    "db": "smart_recipe_db",
    "charset": "utf8mb4"
}

MINIO_CONFIG = {
    "endpoint": "localhost:9000",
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

    # 2. 连接数据库
    conn = pymysql.connect(**DB_CONFIG)
    cursor = conn.cursor(pymysql.cursors.DictCursor)

    try:
        cursor.execute("SELECT id, recipe_name FROM recipe WHERE cover_url IS NULL OR cover_url = ''")
        recipes = cursor.fetchall()
        logger.info(f"发现 {len(recipes)} 个食谱缺少图片")

        for recipe in recipes:
            r_id = recipe['id']
            r_name = recipe['recipe_name']

            # 创建临时文件夹
            if os.path.exists(TEMP_DIR):
                shutil.rmtree(TEMP_DIR)
            os.makedirs(TEMP_DIR)

            logger.info(f"🚀 正在搜索: {r_name}")

            # 3. 使用 Bing 爬虫搜一张图
            bing_crawler = BingImageCrawler(storage={'root_dir': TEMP_DIR}, log_level=logging.ERROR)
            bing_crawler.crawl(keyword=f"{r_name} 成品美食摄影", max_num=1)

            # 4. 检查是否下载成功
            files = os.listdir(TEMP_DIR)
            if not files:
                logger.warning(f"❌ 未搜到图片: {r_name}")
                continue

            local_file_path = os.path.join(TEMP_DIR, files[0])
            file_extension = os.path.splitext(files[0])[1]
            if not file_extension: file_extension = ".jpg"

            # 5. 上传到 MinIO
            object_name = f"{uuid.uuid4().hex}{file_extension}"
            try:
                minio_client.fput_object(
                    MINIO_CONFIG["bucket_name"],
                    object_name,
                    local_file_path
                )

                final_url = f"http://{MINIO_CONFIG['endpoint']}/{MINIO_CONFIG['bucket_name']}/{object_name}"

                # 6. 更新数据库
                cursor.execute("UPDATE recipe SET cover_url = %s WHERE id = %s", (final_url, r_id))
                conn.commit()
                logger.info(f"✅ 成功补全: {r_name} -> {final_url}")
            except Exception as e:
                logger.error(f"上传失败 {r_name}: {e}")

        # 清理临时目录
        if os.path.exists(TEMP_DIR):
            shutil.rmtree(TEMP_DIR)

    finally:
        cursor.close()
        conn.close()


if __name__ == "__main__":
    main()