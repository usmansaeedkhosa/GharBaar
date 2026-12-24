package com.gharbaar.application.service;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  FileStorage   «interface»   (DCD)
 *
 * [GRASP: Protected Variations]  where listing photos and proof documents
 *     are kept is hidden behind this interface. Today: LocalFileStorage
 *     (a folder on the laptop). Later: cloud storage, with no controller
 *     change.
 * [GoF: Strategy]  ListingController and TenancyController receive "a
 *     FileStorage" and do not care which one.
 * =====================================================================
 */
public interface FileStorage {

    List<String> IMAGE_TYPES = List.of("jpg", "jpeg", "png");
    List<String> DOCUMENT_TYPES = List.of("pdf", "jpg", "jpeg", "png");
    long MAX_BYTES = 4L * 1024 * 1024;   // 4 MB per file

    // + isSupportedImage(files): boolean          SD UC-03 step 6
    boolean isSupportedImage(List<File> files);

    // + isSupportedDocument(file): boolean        SD UC-13 step 5
    boolean isSupportedDocument(File file);

    // + store(files): String   (photos, paths joined by ';')   SD UC-03 step 7
    String store(List<File> files);

    // + store(file): String    (one proof document)            SD UC-13 step 6
    String store(File file);

    /** Turns a stored path into something the UI can open (file URL or web URL). */
    String toUrl(String storedPath);

    static String extension(File f) {
        String n = f.getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1).toLowerCase(Locale.ROOT);
    }
}
