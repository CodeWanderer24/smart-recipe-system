package com.chenxu.recipejavabackend.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储业务层接口
 * <p>
 * 定义文件上传相关的业务契约，与底层存储实现（MinIO / 本地磁盘）解耦。
 * Controller 层仅依赖此接口，切换存储方案时只需替换 ServiceImpl，
 * 无需修改 Controller 任何代码。
 *
 * @author chenxu
 */
public interface IFileService {

    /**
     * 上传文件，返回可访问的 URL。
     * <p>
     * 内部包含文件类型校验、大小限制校验，以及使用 UUID 防止同名覆盖逻辑。
     *
     * @param file 前端表单上传的 {@link MultipartFile} 对象
     * @return 上传成功后文件的完整访问 URL（如：http://localhost:9000/recipe-images/uuid.jpg）
     * @throws com.chenxu.recipejavabackend.exception.BusinessException 文件不合法时抛出
     * @throws RuntimeException                                         MinIO
     *                                                                  上传失败时抛出，由全局异常处理器统一响应
     *                                                                  500
     */
    String upload(MultipartFile file);
}
