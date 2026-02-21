package com.espritwallet.utils;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;

/**
 * ImageUtil – Handles profile image file-chooser, saving, and loading.
 */
public class ImageUtil {

    /** Directory to store uploaded profile images. */
    private static final String IMAGE_DIR = System.getProperty("user.home")
            + File.separator + "espritwallet_images";

    static {
        try { Files.createDirectories(Paths.get(IMAGE_DIR)); }
        catch (IOException ignored) {}
    }

    /**
     * Opens a file chooser for image selection.
     */
    public static File chooseImage(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Choisir une photo de profil");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        return fc.showOpenDialog(stage);
    }

    /**
     * Saves an image file to the app's image directory.
     * Returns the saved file's absolute path.
     */
    public static String saveImage(File sourceFile) {
        try {
            String fileName = System.currentTimeMillis() + "_" + sourceFile.getName();
            Path dest = Paths.get(IMAGE_DIR, fileName);
            Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
            return dest.toAbsolutePath().toString();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Loads an image into an ImageView from the given file path.
     * Sets a default avatar if path is null or invalid.
     */
    public static void loadImageIntoView(String imagePath, ImageView imageView) {
        if (imagePath != null && !imagePath.isEmpty()) {
            try {
                File file = new File(imagePath);
                if (file.exists()) {
                    imageView.setImage(new Image(file.toURI().toString()));
                    return;
                }
            } catch (Exception ignored) {}
        }
        // Default – no image set, let CSS handle the placeholder
        imageView.setImage(null);
    }

    /**
     * Loads an image (from path) into an ImageView with center-crop and circular clip.
     */
    public static void loadAvatar(String imagePath, ImageView imageView) {
        if (imagePath != null && !imagePath.isEmpty()) {
            File file = new File(imagePath);
            if (file.exists()) {
                Image image = new Image(file.toURI().toString());
                setAvatar(image, imageView);
            } else {
                imageView.setImage(null);
            }
        } else {
            imageView.setImage(null);
        }
    }

    /**
     * Sets an image into an ImageView with center-crop (square viewport) and circular clip.
     * Use this for setting selected files or loaded images.
     */
    public static void setAvatar(Image image, ImageView imageView) {
        if (image == null) {
            imageView.setImage(null);
            return;
        }

        // 1. Calculate center square viewport
        double w = image.getWidth();
        double h = image.getHeight();
        double dim = Math.min(w, h);
        double x = (w - dim) / 2;
        double y = (h - dim) / 2;

        imageView.setImage(image);
        imageView.setViewport(new javafx.geometry.Rectangle2D(x, y, dim, dim));
        imageView.setSmooth(true);

        // 2. Apply circular clip
        // We assume the imageView has explicit fitWidth/fitHeight set in FXML or code
        double r = Math.min(imageView.getFitWidth(), imageView.getFitHeight()) / 2;
        javafx.scene.shape.Circle clip = new javafx.scene.shape.Circle(
                imageView.getFitWidth() / 2,
                imageView.getFitHeight() / 2,
                r
        );
        imageView.setClip(clip);
    }

    /**
     * Simple circular clip helper (legacy/utility).
     */
    public static void clipToCircle(ImageView imageView) {
        double radius = Math.min(imageView.getFitWidth(), imageView.getFitHeight()) / 2;
        javafx.scene.shape.Circle clip = new javafx.scene.shape.Circle(
                imageView.getFitWidth() / 2,
                imageView.getFitHeight() / 2,
                radius
        );
        imageView.setClip(clip);
    }
}
