package com.dssc.service;

import javafx.scene.image.Image;

import java.io.File;

/**
 * Persistent single-image storage for classrooms and equipment.
 *
 * Only one primary image per record is supported. The database stores a
 * relative path such as "images/classrooms/classroom-<uuid>.png"; the binary
 * data itself lives outside MySQL under DSSCReserve/images.
 *
 * Implemented by ImageStorageServiceImpl and used by:
 *   - admin classroom management (upload / replace / remove)
 *   - admin equipment management
 *   - student inventory cards and View Details screens (loadImage)
 */
public interface ImageStorageService {

    /**
     * Checks that the file is a readable PNG, JPG or JPEG image by decoding
     * its content, not by trusting its extension.
     */
    void validateImage(File sourceFile) throws ImageStorageException;

    /** Persists a chosen file and returns the relative path to store in MySQL. */
    String saveImage(File sourceFile, String category) throws ImageStorageException;

    /** Loads a stored path as a JavaFX image, or null when absent/unreadable. */
    Image loadImage(String storedPath);

    /** Deletes a stored image file. Never throws for a missing file. */
    void deleteImage(String storedPath);

    /** Placeholder icon used when a record has no image. */
    Image getPlaceholder();

    /** Absolute folder that backs the given category ("classrooms"/"equipment"). */
    File getCategoryDirectory(String category);

    /** Unchecked failure carrying an English, user-facing message. */
    class ImageStorageException extends Exception {
        public ImageStorageException(String message) {
            super(message);
        }

        public ImageStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
