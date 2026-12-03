package com.crickethub.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Map<String, String> EXTENSION_MAP = Map.of(
        "image/jpeg", "jpg",
        "image/png", "png",
        "image/webp", "webp"
    );

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an image file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Image file must be 2 MB or smaller");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ENGLISH) : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Only JPEG, PNG, and WEBP image files are allowed");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ENGLISH) : "";
        if (original.endsWith(".exe") || original.endsWith(".sh") || original.endsWith(".bat")
            || original.endsWith(".js") || original.endsWith(".svg")) {
            throw new IllegalArgumentException("Executable or script files are not permitted");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to read uploaded image");
        }

        if (!matchesMagicBytes(contentType, bytes)) {
            throw new IllegalArgumentException("File content does not match a valid JPEG, PNG, or WEBP image");
        }

        String ext = EXTENSION_MAP.getOrDefault(contentType, "jpg");
        String filename = UUID.randomUUID() + "." + ext;
        Path folderPath = uploadRoot.resolve(folder).normalize();
        if (!folderPath.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid upload folder");
        }

        try {
            Files.createDirectories(folderPath);
            Path target = folderPath.resolve(filename).normalize();
            if (!target.startsWith(folderPath)) {
                throw new IllegalArgumentException("Invalid upload file path");
            }
            Files.write(target, bytes);
            return "/uploads/" + folder + "/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }
    }

    public void deleteLocalUpload(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        String relative = url.substring("/uploads/".length());
        try {
            Path target = uploadRoot.resolve(relative).normalize();
            if (target.startsWith(uploadRoot)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private boolean matchesMagicBytes(String contentType, byte[] bytes) {
        if (bytes.length < 12) return false;
        return switch (contentType) {
            case "image/jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "image/png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
            case "image/webp" -> bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }
}
