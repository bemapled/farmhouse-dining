package com.farmhouse.service.impl;

import com.farmhouse.config.FileUploadConfig;
import com.farmhouse.exception.BusinessException;
import com.farmhouse.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 文件上传服务实现类
 * 处理文件校验、存储路径生成和文件持久化
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    /** 文件上传配置（从application.yml读取上传根路径等参数） */
    private final FileUploadConfig fileUploadConfig;

    /** 允许上传的图片MIME类型白名单 */
    private static final Set<String> ALLOWED_IMAGE_TYPES = new HashSet<>(Arrays.asList(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp"
    ));

    /** 允许上传的图片扩展名白名单 */
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "gif", "webp"
    ));

    /** 文件大小上限：5MB */
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    /** 日期格式化器：yyyyMMdd */
    private static final DateTimeFormatter DIR_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    /**
     * 上传文件到服务器
     * 1. 校验文件类型（仅允许jpg/png/gif/webp）
     * 2. 校验文件大小（不超过5MB）
     * 3. 生成唯一文件名（UUID + 原始扩展名）
     * 4. 按类型和日期创建存储目录
     * 5. 保存文件并返回访问URL
     *
     * @param file 上传的文件对象
     * @param type 文件分类目录名（如 avatar、dish、banner）
     * @return 包含文件访问信息的Map：
     *         - url: 文件访问相对路径（如 /upload/dish/20240804/abc123.jpg）
     *         - originalName: 原始文件名
     *         - size: 文件字节大小
     *         - contentType: MIME类型
     * @throws BusinessException 文件类型不合法或大小超限时抛出
     */
    @Override
    public Map<String, Object> upload(MultipartFile file, String type) {
        // 校验文件是否为空
        if (file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        // 获取原始文件名和扩展名
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            // 提取最后一个点之后的扩展名并转为小写
            extension = originalFilename.substring(originalFilename.lastIndexOf(".") + 1).toLowerCase();
        }

        // 校验文件扩展名是否在允许列表中
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("不支持的文件格式，仅允许 jpg、png、gif、webp");
        }

        // 校验MIME类型（双重校验，防止伪造扩展名）
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new BusinessException("不支持的文件类型，仅允许上传图片文件");
        }

        // 校验文件大小（不超过5MB）
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("文件大小不能超过5MB");
        }

        // 生成唯一文件名：UUID + 原始扩展名（避免文件名冲突）
        String newFileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        // 构建存储目录路径：uploadBasePath/type/yyyyMMdd/
        String todayDate = LocalDate.now().format(DIR_DATE_FORMATTER);
        String dirPath = fileUploadConfig.getUploadPath() + File.separator + type + File.separator + todayDate;

        try {
            // 创建目录（含不存在的父目录）
            Path dir = Paths.get(dirPath);
            Files.createDirectories(dir);

            // 保存文件到目标路径
            Path filePath = dir.resolve(newFileName);
            file.transferTo(filePath.toFile());

            // 构建文件访问URL（相对路径，前端可通过Nginx或Spring静态资源映射访问）
            String url = "/upload/" + type + "/" + todayDate + "/" + newFileName;

            // 组装返回数据
            Map<String, Object> result = new HashMap<>();
            result.put("url", url);
            result.put("originalName", originalFilename);
            result.put("size", file.getSize());
            result.put("contentType", contentType);

            log.info("文件上传成功：originalName={}, savedAs={}, size={}bytes", originalFilename, newFileName, file.getSize());
            return result;

        } catch (IOException e) {
            log.error("文件保存失败：{}", e.getMessage(), e);
            throw new BusinessException("文件上传失败，请稍后重试");
        }
    }
}
