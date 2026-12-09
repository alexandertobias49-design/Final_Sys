package com.dssc.service.impl;

import com.dssc.service.ImageService;
import com.dssc.service.ImageStorageService;

import javafx.scene.image.Image;

/**
 * Student-side image loader.
 *
 * Delegates to ImageStorageServiceImpl so a stored relative path
 * ("images/classrooms/....png"), a legacy absolute path and a bundled classpath
 * resource all resolve to the same single image shown in the inventory,
 * View Details and reservation screens.
 */
public class ImageServiceImpl implements ImageService {

    private final ImageStorageService imageStorageService;

    public ImageServiceImpl() {
        this.imageStorageService = new ImageStorageServiceImpl();
    }

    @Override
    public Image loadImage(String imagePath) {
        return imageStorageService.loadImage(imagePath);
    }
}
