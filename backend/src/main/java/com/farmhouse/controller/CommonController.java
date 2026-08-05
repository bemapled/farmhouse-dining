package com.farmhouse.controller;

import com.farmhouse.dto.Result;
import com.farmhouse.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 通用功能控制器
 * <p>
 * 提供文件上传等跨模块通用功能。
 * 所有接口路径以 /api/common 为前缀。
 * 文件上传需管理员或员工角色方可执行。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class CommonController {

    private final FileService fileService;

    /**
     * 文件上传
     * <p>
     * 功能：上传图片等文件到服务器，支持 jpg/png/gif/webp 格式，文件大小不超过5MB。
     *       上传成功后返回文件的访问路径及相关元信息。
     * 权限：需登录（任何角色均可上传）。
     *
     * @param file 上传的文件对象（MultipartFile，表单字段名为 file）
     * @param type 文件分类目录（默认 "dish"，可选值如 avatar、dish、banner 等），
     *             用于将文件存入不同的子目录
     * @return Result — code=200，message="上传成功"，
     *         data=包含 url（访问路径）、originalName（原始文件名）、
     *         size（文件大小字节数）、contentType（MIME类型）的 Map
     */
    @PostMapping("/upload")
    public Result upload(@RequestParam MultipartFile file,
                         @RequestParam(defaultValue = "dish") String type) {
        Map<String, Object> uploadResult = fileService.upload(file, type);
        return Result.ok("上传成功", uploadResult);
    }
}
