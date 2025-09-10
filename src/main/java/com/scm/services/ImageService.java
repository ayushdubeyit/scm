package com.scm.services;

import org.springframework.web.multipart.MultipartFile;

public interface ImageService {

    /**
     * Upload an image file to the local uploads directory
     * @param file The multipart file to upload
     * @param folder The folder name (not used in local implementation)
     * @return The filename of the uploaded image
     */
    String uploadImage(MultipartFile file, String folder);

    /**
     * Delete an image file from the local uploads directory
     * @param filename The filename to delete
     */
    void deleteImage(String filename);

    /**
     * Get the web-accessible path for an image
     * @param filename The filename of the image
     * @return The web path to access the image
     */
    String getImagePath(String filename);
}
