package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.common.config.StorageProperties;
import com.suda.ragassistant.common.util.IdGenerator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentStorageService {

    private final StorageProperties storageProperties;

    public DocumentStorageService(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    public String store(String documentId, MultipartFile file) throws IOException {
        Path rootPath = Paths.get(storageProperties.getUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(rootPath);
        String extension = extension(file.getOriginalFilename());
        String storedFilename = documentId + "-" + IdGenerator.shortUuid() + "." + extension;
        Path target = rootPath.resolve(storedFilename);
        file.transferTo(target);
        return target.toString();
    }

    private String extension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "txt";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
