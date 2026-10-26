package com.centernit.webportal.service;

import com.centernit.webportal.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Сохранение загруженных файлов на диск.
 * Имя файла генерируется на сервере (UUID + проверенное расширение) — имя от клиента
 * в путь не попадает, поэтому path traversal вида "../../" невозможен.
 */
@Slf4j
@Service
public class FileStorageService {

    public static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "webm", "mov", "m4v");
    public static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    public static final Set<String> DOCUMENT_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");
    public static final Set<String> PDF_EXTENSIONS = Set.of("pdf");

    public Path store(MultipartFile file, String directory, Set<String> allowedExtensions, String... contentTypePrefixes) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Файл не выбран");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!allowedExtensions.contains(extension)) {
            throw new BadRequestException("Недопустимый тип файла. Разрешено: " + String.join(", ", allowedExtensions));
        }
        String contentType = file.getContentType();
        if (contentType != null && java.util.Arrays.stream(contentTypePrefixes)
                .noneMatch(prefix -> contentType.toLowerCase(Locale.ROOT).startsWith(prefix))) {
            throw new BadRequestException("Недопустимый тип файла");
        }

        Path dir = Paths.get(directory).toAbsolutePath().normalize();
        Path target = dir.resolve(UUID.randomUUID() + "." + extension).normalize();
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(dir);
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сохранить файл", e);
        }
        log.info("Stored file {} ({} bytes)", target.getFileName(), file.getSize());
        return target;
    }

    public void deleteQuietly(String path) {
        if (!StringUtils.hasText(path)) {
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(path));
        } catch (IOException | RuntimeException e) {
            log.warn("Failed to delete file {}: {}", path, e.getMessage());
        }
    }

    /** Безопасное имя для показа: только имя файла, без путей и управляющих символов. */
    public static String displayName(String original) {
        String name = StringUtils.getFilename(original == null ? "" : original.replace('\\', '/'));
        name = name == null ? "" : name.replaceAll("[\\p{Cntrl}\"<>|]", "").trim();
        if (name.isEmpty()) {
            return "document";
        }
        return name.length() > 150 ? name.substring(name.length() - 150) : name;
    }

    private static String extensionOf(String filename) {
        String ext = StringUtils.getFilenameExtension(filename);
        return ext == null ? "" : ext.toLowerCase(Locale.ROOT);
    }
}
