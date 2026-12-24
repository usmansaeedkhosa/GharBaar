package com.gharbaar.application.service;

import com.gharbaar.application.BusinessException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  LocalFileStorage  implements FileStorage  (DCD)
 * Copies uploaded files into a folder (baseDir = "uploads") and saves only
 * the relative path in MySQL (photo_path / proof_document columns).
 * Proof documents go to uploads/proofs, which only the Admin screen opens
 * (UC-13 special requirement).
 * [OOP: Polymorphism / "implements"]
 * =====================================================================
 */
public class LocalFileStorage implements FileStorage {

    private final String baseDir;            // - baseDir: String

    public LocalFileStorage(String baseDir) { this.baseDir = baseDir; }

    @Override
    public boolean isSupportedImage(List<File> files) {
        return files != null && !files.isEmpty() && files.stream()
                .allMatch(f -> IMAGE_TYPES.contains(FileStorage.extension(f)) && f.length() <= MAX_BYTES);
    }

    @Override
    public boolean isSupportedDocument(File file) {
        return file != null && DOCUMENT_TYPES.contains(FileStorage.extension(file)) && file.length() <= MAX_BYTES;
    }

    @Override
    public String store(List<File> files) {
        List<String> paths = new ArrayList<>();
        for (File f : files) paths.add(copy(f, "photos"));
        return String.join(";", paths);
    }

    @Override
    public String store(File file) {
        return copy(file, "proofs");
    }

    private String copy(File file, String folder) {
        try {
            Path dir = Files.createDirectories(Path.of(baseDir, folder));
            String name = UUID.randomUUID() + "." + FileStorage.extension(file);
            Files.copy(file.toPath(), dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            return folder + "/" + name;                       // relative path saved in the database
        } catch (IOException e) {
            throw new BusinessException("Could not save file " + file.getName());   // [EXCEPTION HANDLING]
        }
    }

    @Override
    public String toUrl(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) return null;
        if (storedPath.startsWith("http")) return storedPath;               // demo photos from the web
        File f = Path.of(baseDir, storedPath).toFile();
        return f.exists() ? f.toURI().toString() : null;
    }
}
