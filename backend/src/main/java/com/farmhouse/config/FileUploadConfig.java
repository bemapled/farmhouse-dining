/*
 * ============================================================
 * FileUploadConfig.java — 文件上传路径配置
 * ============================================================
 * 功能说明：
 *   1. 从 application.yml 中读取 upload.path 配置
 *   2. 提供 getUploadPath() 方法供 FileService 使用
 * ============================================================
 */

package com.farmhouse.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Getter
@Component
public class FileUploadConfig {

    /**
     * 文件上传根目录（从 application.yml 的 upload.path 读取，默认 ./uploads）
     */
    @Value("${upload.path:./uploads}")
    private String uploadPath;
}
