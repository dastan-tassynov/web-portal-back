package com.centernit.webportal.service;

import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class AdminReportService {
    private final UserCourseProgressRepository progressRepository;

    public AdminReportService(UserCourseProgressRepository progressRepository) {
        this.progressRepository = progressRepository;
    }

    // Генерация Excel файла со списком успеваемости по конкретному предмету
    public byte[] generateSubjectReportExcel(Long subjectId) throws IOException {
        // Добавим в репозиторий метод поиска прогресса по ID предмета
        List<UserCourseProgress> progressList = progressRepository.findAllBySubjectId(subjectId);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Успеваемость");

            // Настройка стилей для шапки таблицы
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(IndexedColors.BLUE_GREY.getIndex());
            headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerCellStyle.setAlignment(HorizontalAlignment.CENTER);

            // Создание строки заголовков
            Row headerRow = sheet.createRow(0);
            String[] columns = {"ID прогресса", "ФИО Пользователя", "ИИН (Логин)", "Номер телефона", "Результат (%)", "Статус", "Кол-во попыток"};

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerCellStyle);
            }

            // Заполнение таблицы данными из БД
            int rowIdx = 1;
            for (UserCourseProgress progress : progressList) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(progress.getId());
                row.createCell(1).setCellValue(progress.getUser().getFullName());
                row.createCell(2).setCellValue(progress.getUser().getUsername());
                row.createCell(3).setCellValue(progress.getUser().getPhoneNumber());
                row.createCell(4).setCellValue(progress.getLastScore() != null ? progress.getLastScore() : 0);
                row.createCell(5).setCellValue(progress.isCompleted() ? "Сдано (Сертификат доступен)" : "В процессе / Не сдано");
                row.createCell(6).setCellValue(progress.getAttemptsCount());
            }

            // Автоматическое выравнивание ширины колонок под контент
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }
}
