package com.campuscarry.common.storage;

import com.campuscarry.common.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Local-filesystem file storage. Files are written under a configured root
 * directory and served back out via {@code GET /files/**} (see
 * {@link com.campuscarry.config.SecurityConfig}, which permits that path).
 * Swap this implementation for an S3/GCS-backed one later without touching
 * callers — they only depend on this interface's return value: a public URL.
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private static final Set<String> ALLOWED_IMAGE_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/heic");

    /**
     * Stores {@code file} directly under {@code rootDir} and returns the
     * public URL the caller should persist, built as
     * {@code trimTrailingSlash(publicUrlPrefix) + "/" + generatedFilename}.
     * Callers pass a category-specific {@code rootDir}/{@code publicUrlPrefix}
     * pair (e.g. student IDs vs. purchase receipts) — see
     * {@link com.campuscarry.config.WebMvcConfig} for the matching resource
     * handler that serves each category back out.
     */
    public String storeImage(MultipartFile file, String rootDir, String publicUrlPrefix) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("A file is required.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException(
                    "Unsupported file type. Allowed types: " + String.join(", ", ALLOWED_IMAGE_TYPES));
        }

        try {
            Path targetDir = Path.of(rootDir).normalize();
            Files.createDirectories(targetDir);

            String extension = extensionFor(contentType);
            String filename = UUID.randomUUID() + extension;
            Path targetFile = targetDir.resolve(filename);

            try (var inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }

            String url = StringUtils.trimTrailingCharacter(publicUrlPrefix, '/') + "/" + filename;
            log.debug("Stored file at {} -> {}", targetFile, url);
            return url;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }
    }

    private String extensionFor(String contentType) {
        return switch (contentType.toLowerCase()) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/heic" -> ".heic";
            default -> "";
        };
    }
}
