package com.fixi.service;

import com.fixi.config.FixiPathResolver;
import com.fixi.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> AUDIO = Set.of("audio/webm", "audio/wav", "audio/mpeg", "audio/ogg", "audio/mp4");
    private static final Set<String> IMAGES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final Path root;

    public FileStorageService(FixiPathResolver pathResolver) throws IOException {
        this.root = pathResolver.uploadRoot();
        Files.createDirectories(root.resolve("audio"));
        Files.createDirectories(root.resolve("images"));
        Files.createDirectories(root.resolve("docs"));
        Files.createDirectories(root.resolve("products"));
    }

    public String storeAudio(MultipartFile file) { return store(file, "audio", AUDIO); }
    public String storeImage(MultipartFile file) { return store(file, "images", IMAGES); }
    public String storeDoc(MultipartFile file) {
        return store(file, "docs", Set.of("application/pdf", "image/jpeg", "image/png"));
    }

    private String store(MultipartFile file, String folder, Set<String> allowed) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File is required");
        }
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        if (!allowed.contains(contentType) && !contentType.startsWith("audio/") && !contentType.startsWith("image/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type: " + contentType);
        }
        String ext = extension(file.getOriginalFilename(), contentType);
        String filename = UUID.randomUUID() + ext;
        try {
            Path target = root.resolve(folder).resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return folder + "/" + filename;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
        }
    }

    private String extension(String original, String contentType) {
        if (original != null && original.contains(".")) {
            return original.substring(original.lastIndexOf('.'));
        }
        if (contentType.contains("webm")) return ".webm";
        if (contentType.contains("png")) return ".png";
        if (contentType.contains("jpeg")) return ".jpg";
        if (contentType.contains("pdf")) return ".pdf";
        return ".bin";
    }

    public Path resolve(String relative) {
        return root.resolve(relative).normalize();
    }
}
