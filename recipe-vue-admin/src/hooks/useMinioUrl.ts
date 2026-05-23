export function useMinioUrl() {
  /**
   * 获取完整图片路径（拼接MinIO地址）
   * @param url 后端返回的文件名或完整URL
   * @returns 完整可访问的 HTTP 图片地址
   */
  const getFullImageUrl = (url: string | null | undefined) => {
    if (!url) return '';
    // 如果已经是完整路径，则直接返回
    if (url.startsWith('http://') || url.startsWith('https://')) {
      return url;
    }
    // TODO: 后期线上部署时，可以将其改为读取环境变量中的 MINIO_ENDPOINT
    const minioEndpoint = 'http://localhost:9000/recipe-images';
    
    // 避免出现双斜杠（例如：http://localhost:9000/recipe-images//test.jpg）
    const cleanUrl = url.startsWith('/') ? url.substring(1) : url;
    return `${minioEndpoint}/${cleanUrl}`;
  };

  return {
    getFullImageUrl
  };
}
