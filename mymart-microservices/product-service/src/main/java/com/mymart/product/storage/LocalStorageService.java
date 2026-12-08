package com.mymart.product.storage;

import com.mymart.common.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private static final List<String> ALLOWED_TYPES = List.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    private final Path baseDir;

    public LocalStorageService(@Value("${app.storage.local-dir:./uploads}") String localDir) {
        this.baseDir = Paths.get(localDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory: " + baseDir, e);
        }
    }

    @Override
    public String upload(MultipartFile file, String directory) throws Exception {
        validate(file);
        String extension = extensionOf(file.getOriginalFilename());
        String fileName = UUID.randomUUID() + extension;
        Path targetDir = baseDir.resolve(directory).normalize();
        Files.createDirectories(targetDir);
        Path target = targetDir.resolve(fileName);
        file.transferTo(target);
        return "/uploads/" + directory + "/" + fileName;
    }

    @Override
    public String getPublicUrl(String key) {
        return key;
    }

    @Override
    public void delete(String key) throws Exception {
        if (key == null || key.isBlank()) return;
        String relative = key.startsWith("/uploads/") ? key.substring("/uploads/".length()) : key;
        Path path = baseDir.resolve(relative).normalize();
        if (path.startsWith(baseDir)) {
            Files.deleteIfExists(path);
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BadRequestException("File size exceeds 5MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only JPEG, PNG, WEBP or GIF images are allowed");
        }
    }

    private String extensionOf(String filename) {
        if (filename == null) return ".jpg";
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot).toLowerCase() : ".jpg";
    }
}
