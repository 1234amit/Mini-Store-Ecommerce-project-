// com.example.mini_store.storage.FileStorage.java
package com.example.mini_store.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.util.Comparator;
import java.util.UUID;

@Component
public class FileStorage {

    private final Path root;

    public FileStorage(@Value("${app.upload-dir}") String uploadDir) throws IOException {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.root);
    }

    public String saveProductImage(Integer productId, MultipartFile file) throws IOException {
        String ext = getExt(file.getOriginalFilename());
        String safeName = UUID.randomUUID() + (ext.isEmpty() ? "" : "." + ext);
        Path dir = root.resolve("products").resolve(String.valueOf(productId));
        Files.createDirectories(dir);

        Path target = dir.resolve(safeName);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        // public URL we can serve via WebConfig
        return "/uploads/products/" + productId + "/" + safeName;
    }

    private static String getExt(String name) {
        if (name == null) return "";
        int i = name.lastIndexOf('.');
        return (i == -1) ? "" : name.substring(i + 1);
    }

    public void deleteProductFolder(int productId) {
        Path folder = root.resolve(String.valueOf(productId));
        if (Files.exists(folder)) {
            try (var walk = Files.walk(folder)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
            } catch (IOException ignored) {}
        }
    }

    public void deleteProductImageByUrl(String url) {
        // Expected url format: /uploads/products/{id}/{filename}
        try {
            var parts = URI.create("file://" + url).getPath().split("/");
            if (parts.length >= 5) {
                String id = parts[3];       // "products/{id}/{file}"
                String filename = parts[4];
                Path p = root.resolve(id).resolve(filename);
                Files.deleteIfExists(p);
            }
        } catch (Exception ignored) {}
    }
}
