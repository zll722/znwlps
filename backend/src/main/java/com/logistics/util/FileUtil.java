package com.logistics.util;

import com.logistics.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class FileUtil {

    @Value("${upload.path}")
    private String uploadPath;

    private static final List<String> ALLOWED_TYPES = Arrays.asList(
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
    );

    private static final long MAX_SIZE = 10 * 1024 * 1024L;

    public String upload(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new BusinessException("只支持上传图片文件（jpg/png/gif）");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("文件大小不能超过10MB");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;

        try {
            Path dirPath = Paths.get(uploadPath, subDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }
            Path destPath = dirPath.resolve(fileName);
            file.transferTo(destPath.toFile());
            return "/uploads/" + subDir + "/" + fileName;
        } catch (IOException e) {
            log.error("文件上传失败: ", e);
            throw new BusinessException("文件上传失败，请重试");
        }
    }

    public String upload(MultipartFile file) {
        return upload(file, "common");
    }

    public void delete(String filePath) {
        if (filePath == null || !filePath.startsWith("/uploads/")) return;
        String relativePath = filePath.substring("/uploads/".length());
        Path fullPath = Paths.get(uploadPath, relativePath);
        try {
            Files.deleteIfExists(fullPath);
        } catch (IOException e) {
            log.warn("删除文件失败: {}", filePath);
        }
    }
}
