package com.travel.guide.controller;

import com.travel.guide.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final Logger log = LoggerFactory.getLogger(UploadController.class);

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final String baseDir;
    private final String imageDir;
    private final long maxSizeBytes;

    public UploadController(
            @Value("${app.upload.base-dir}") String baseDir,
            @Value("${app.upload.image-dir}") String imageDir,
            @Value("${app.upload.max-size-mb}") long maxSizeMb) {
        this.baseDir = baseDir;
        this.imageDir = imageDir;
        this.maxSizeBytes = maxSizeMb * 1024 * 1024;
    }

    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.fail("请选择图片文件");
        }

        if (file.getSize() > maxSizeBytes) {
            return Result.fail("文件大小不能超过 " + (maxSizeBytes / 1024 / 1024) + "MB");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
        }

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            return Result.fail("不支持的文件类型，仅允许 jpg、jpeg、png、webp、gif");
        }

        try {
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            String relativePath = imageDir + "/" + datePath;

            Path uploadPath = Paths.get(baseDir, relativePath).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            Path filePath = uploadPath.resolve(filename);
            file.transferTo(filePath.toFile());

            String url = "/uploads/" + relativePath + "/" + filename;

            log.info("图片上传成功: {} -> {}", originalFilename, url);

            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("filename", filename);
            result.put("originalName", originalFilename);

            return Result.success(result);
        } catch (IOException e) {
            log.error("图片上传失败", e);
            return Result.fail("上传失败，请稍后重试");
        }
    }
}