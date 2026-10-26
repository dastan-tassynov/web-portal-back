package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;

/** Публичные PDF (образовательные программы на лендингах). */
@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");

    private final AppProperties properties;

    public File getPdf(String id) {
        if (id == null || !SAFE_ID.matcher(id).matches()) {
            throw new NotFoundException("Документ не найден");
        }
        Path dir = Paths.get(properties.getStorage().getDocumentsDir()).toAbsolutePath().normalize();
        Path file = dir.resolve(id + ".pdf").normalize();
        if (!file.startsWith(dir) || !file.toFile().isFile()) {
            throw new NotFoundException("Документ не найден");
        }
        return file.toFile();
    }
}
