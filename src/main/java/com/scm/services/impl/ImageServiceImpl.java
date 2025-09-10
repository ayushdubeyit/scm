package com.scm.services.impl;

import com.scm.services.ImageService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class ImageServiceImpl implements ImageService {

    private static final String UPLOAD_DIR = "uploads/";
    private static final String DEFAULT_IMAGE = "default.png";

    @Override
    public String uploadImage(MultipartFile file, String folder) {
        try {
            // Create uploads directory if it doesn't exist
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            String uniqueFilename = UUID.randomUUID().toString() + fileExtension;
            
            // Save file to uploads directory
            Path filePath = uploadPath.resolve(uniqueFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // Return relative path for database storage
            return uniqueFilename;
            
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload image: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteImage(String filename) {
        if (filename != null && !filename.isEmpty() && !filename.equals(DEFAULT_IMAGE)) {
            // Skip deletion for external URLs
            String lower = filename.toLowerCase();
            if (lower.startsWith("http://") || lower.startsWith("https://")) {
                return;
            }
            try {
                Path filePath = Paths.get(UPLOAD_DIR + filename);
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                // Log error but don't throw exception to avoid breaking the flow
                System.err.println("Failed to delete image: " + filename + " - " + e.getMessage());
            }
        }
    }

    @Override
    public String getImagePath(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "/uploads/" + DEFAULT_IMAGE;
        }
        String lower = filename.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return filename;
        }
        return "/uploads/" + filename;
    }
}

