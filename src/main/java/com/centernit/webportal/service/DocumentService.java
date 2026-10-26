package com.centernit.webportal.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileNotFoundException;

@Service
public class DocumentService {
    // Путь к папке, где лежат PDF, например: /var/www/uploads/docs/
    @Value("${app.upload.dir}")
    private String uploadDir;

    public File getFileAsResource(String id) throws FileNotFoundException {
        // Убираем потенциально опасные символы для безопасности
        String cleanId = id.replaceAll("[^a-zA-Z0-9._-]", "");
        File file = new File(uploadDir + File.separator + cleanId + ".pdf");

        if (!file.exists()) {
            throw new FileNotFoundException("Файл не найден: " + cleanId);
        }
        return file;
    }
}
