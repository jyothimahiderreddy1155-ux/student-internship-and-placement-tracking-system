package com.campusplace.service;

import com.campusplace.exception.BusinessRuleException;
import com.campusplace.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.UUID;

@Slf4j
@Service
public class LocalFileStorageService implements FileStorageService {

    private final Path rootLocation;

    public LocalFileStorageService(@Value("${app.storage.base-dir}") String baseDir) {
        this.rootLocation = Paths.get(baseDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize storage directory: " + this.rootLocation, ex);
        }
    }

    @Override
    public String storePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Uploaded file is empty");
        }
        String key = UUID.randomUUID() + ".pdf";
        Path dest = this.rootLocation.resolve(key).normalize();
        if (!dest.startsWith(this.rootLocation)) {
            throw new BusinessRuleException("Invalid storage path");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
            return key;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store PDF file", ex);
        }
    }

    @Override
    public void storeBytes(String storageKey, byte[] content) {
        try {
            Path dest = this.rootLocation.resolve(storageKey).normalize();
            if (!dest.startsWith(this.rootLocation)) {
                throw new BusinessRuleException("Invalid storage path");
            }
            Files.write(dest, content);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store file bytes", ex);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        try {
            Path file = this.rootLocation.resolve(storageKey).normalize();
            if (!file.startsWith(this.rootLocation) || !Files.exists(file)) {
                throw new ResourceNotFoundException("Resume file not found in storage");
            }
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume file is not readable");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid resume path");
        }
    }

    @Override
    public void deleteIfExists(String storageKey) {
        try {
            Path file = this.rootLocation.resolve(storageKey).normalize();
            if (file.startsWith(this.rootLocation)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException ex) {
            log.warn("Failed to delete file {}: {}", storageKey, ex.getMessage());
        }
    }
}
