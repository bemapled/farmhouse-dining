package com.farmhouse.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 文件上传服务接口
 * 处理图片等文件的上传和存储
 */
public interface FileService {

    /**
     * 上传文件到服务器
     * 支持jpg/png/gif/webp格式，文件大小不超过5MB
     *
     * @param file 上传的文件对象
     * @param type 文件分类目录（如 avatar、dish、banner 等）
     * @return 包含url（访问路径）、originalName（原始文件名）、
     *         size（文件大小字节数）、contentType（MIME类型）的Map
     */
    Map<String, Object> upload(MultipartFile file, String type);
}
