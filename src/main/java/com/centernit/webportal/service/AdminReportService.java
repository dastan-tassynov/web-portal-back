package com.centernit.webportal.service;

import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** Ведомость успеваемости по курсу в Excel. */
@Service
@RequiredArgsConstructor
public class AdminReportService {

    private static final String[] COLUMNS = {
            "ID", "ФИО", "ИИН", "E-mail", "Телефон", "Результат (%)", "Статус", "Попыток"
    };

    private final UserCourseProgressRepository progressRepository;

    @Transactional(readOnly = true)
    public byte[] generateSubjectReport(Long subjectId) {
        List<UserCourseProgress> rows = progressRepository.findAllBySubjectIdOrderByIdAsc(subjectId);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Успеваемость");
            CellStyle headerStyle = headerStyle(workbook);

            Row header = sheet.createRow(0);
            for (int i = 0; i < COLUMNS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(COLUMNS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (UserCourseProgress progress : rows) {
                User user = progress.getUser();
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(progress.getId());
                row.createCell(1).setCellValue(nullToEmpty(user.getFullName()));
                row.createCell(2).setCellValue(nullToEmpty(user.getIin()));
                row.createCell(3).setCellValue(nullToEmpty(user.getUsername()));
                row.createCell(4).setCellValue(nullToEmpty(user.getPhoneNumber()));
                row.createCell(5).setCellValue(progress.getLastScore() != null ? progress.getLastScore() : 0);
                row.createCell(6).setCellValue(progress.isCompleted() ? "Сдано" : "Не сдано");
                row.createCell(7).setCellValue(progress.getAttemptsCount() != null ? progress.getAttemptsCount() : 0);
            }
            for (int i = 0; i < COLUMNS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сформировать отчёт", e);
        }
    }

    private static CellStyle headerStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.BLUE_GREY.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
