package com.ronsmart.app.utils;

import javafx.scene.image.Image;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves product and branding images from local filesystem paths or bundled
 * classpath resources, caching loaded {@link Image} instances.
 */
public final class ImageResolver {

    private static final Map<String, Image> CACHE = new ConcurrentHashMap<>();

    private ImageResolver() {}

    public static Image resolveProductImage(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return getLogoImage();
        }
        Image cached = CACHE.get(imagePath);
        if (cached != null) {
            return cached;
        }

        Image resolved = loadFromFile(imagePath);
        if (resolved == null) {
            String fileName = new File(imagePath).getName();
            resolved = loadFromClasspath("/com/ronsmart/product_images/" + fileName);
        }
        if (resolved == null) {
            resolved = getLogoImage();
        }
        if (resolved != null) {
            CACHE.put(imagePath, resolved);
        }
        return resolved;
    }

    public static Image getLogoImage() {
        return CACHE.computeIfAbsent("__logo__",
                k -> loadFromClasspath("/com/ronsmart/images/logo.png"));
    }

    private static Image loadFromFile(String path) {
        try {
            File file = new File(path);
            if (file.exists() && file.isFile()) {
                return new Image(file.toURI().toString(), true);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static Image loadFromClasspath(String resourcePath) {
        try {
            URL url = ImageResolver.class.getResource(resourcePath);
            if (url != null) {
                return new Image(url.toExternalForm(), true);
            }
            try (InputStream is = ImageResolver.class.getResourceAsStream(resourcePath)) {
                if (is != null) {
                    return new Image(is);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
