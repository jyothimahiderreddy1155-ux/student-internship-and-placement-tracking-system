package com.campusplace.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    String storePdf(MultipartFile file);
    void storeBytes(String storageKey, byte[] content);
    Resource loadAsResource(String storageKey);
    void deleteIfExists(String storageKey);
}
