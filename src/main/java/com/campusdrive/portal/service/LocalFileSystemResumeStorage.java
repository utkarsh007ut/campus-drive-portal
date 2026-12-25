package com.campusdrive.portal.service;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Local filesystem implementation of {@link ResumeStorage}. Files are stored in a
 * configurable directory outside of public web resources, using UUID-based safe
 * filenames to prevent path traversal and collisions.
 */
@Component
public class LocalFileSystemResumeStorage implements ResumeStorage {

    private Path baseDir;

    @Value("${app.resume.storage-dir:./data/resumes}")
    private String storageDir;

    @PostConstruct
    void init() {
        this.baseDir = Path.of(storageDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create resume storage directory: " + baseDir, e);
        }
    }

    @Override
    public String store(InputStream stream, String originalFilename, long size) throws IOException {
        String extension = "";
        int dot = originalFilename.lastIndexOf('.');
        if (dot > 0 && dot < originalFilename.length() - 1) {
            extension = originalFilename.substring(dot); // includes the dot, e.g. ".pdf"
        }
        String storageFilename = UUID.randomUUID().toString() + extension;
        Path target = baseDir.resolve(storageFilename);
        try (InputStream in = stream) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return storageFilename;
    }

    @Override
    public InputStream retrieve(String storageFilename) throws IOException {
        Path target = baseDir.resolve(normalize(storageFilename));
        if (!Files.isReadable(target)) {
            throw new IOException("Resume file not found: " + storageFilename);
        }
        return new FileInputStream(target.toFile());
    }

    @Override
    public void delete(String storageFilename) throws IOException {
        Path target = baseDir.resolve(normalize(storageFilename));
        if (Files.exists(target)) {
            Files.delete(target);
        }
    }

    /**
     * Prevents path traversal by rejecting any filename containing path separators
     * or ".." segments after UUID generation (defensive; store() generates safe names).
     */
    private String normalize(String storageFilename) {
        if (storageFilename == null || storageFilename.contains(File.separator)
                || storageFilename.contains("\\") || storageFilename.contains("..")) {
            throw new IllegalArgumentException("Unsafe storage filename: " + storageFilename);
        }
        return storageFilename;
    }
}
