package com.cdran.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Saves uploaded case photos as files in the upload folder (app.upload.dir, default "uploads/").
 * Only the returned relative path is stored in the database (CaseImage.filePath).
 * Files get a random UUID name, so two uploads never overwrite each other and names cannot be guessed.
 * WebConfig serves the folder at /uploads/** for logged-in users.
 */
@Service
public class ImageStorageService {

    private final Path uploadRoot;

    public ImageStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath();
    }

    /** Stores the file and returns its path relative to the upload folder, e.g. "cases/3f2a....jpg". */
    public String store(MultipartFile file) {
        String extension = "image/png".equals(file.getContentType()) ? ".png" : ".jpg";
        String relativePath = "cases/" + UUID.randomUUID() + extension;
        Path target = uploadRoot.resolve(relativePath);
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(target.getParent());
            Files.copy(in, target);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save uploaded image", e);
        }
        return relativePath;
    }

    /** Absolute location on disk of a stored image (relative path as kept in CaseImage.filePath). */
    public Path resolve(String relativePath) {
        Path target = uploadRoot.resolve(relativePath).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Path escapes the upload folder: " + relativePath);
        }
        return target;
    }

    /** Stores already-processed image bytes (e.g. a converted chatbot photo) and returns the relative path. */
    public String store(byte[] data, String extension, String folder) {
        String relativePath = folder + "/" + UUID.randomUUID() + extension;
        Path target = uploadRoot.resolve(relativePath);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save image", e);
        }
        return relativePath;
    }

    /** Removes a stored file if it exists (used when a request fails after the photo was saved). */
    public void delete(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete stored image", e);
        }
    }

    /** Absolute upload folder, logged at startup so a missing volume mount is easy to spot. */
    public Path getUploadRoot() {
        return uploadRoot;
    }
}
