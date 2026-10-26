package com.centernit.webportal.service;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.CertificateRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class CertificateService {
    private final CertificateRepository certificateRepository;

    // Базовый веб-адрес государственного реестра для генерации QR-кодов
    private final String BASE_PORTAL_URL = "https://db.orleu-edu.kz/Certificate/MyCertificate";
    private static final String ORLEU_API_URL = "https://api.orleu-edu.kz/import?bin=110440021267";
    private static final String AUTH_TOKEN = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJodHRwOi8vc2NoZW1hcy54bWxzb2FwLm9yZy93cy8yMDA1LzA1L2lkZW50aXR5L2NsYWltcy9uYW1lIjoiY2VudHItYmlsaW1AbGlzdC5ydSIsImh0dHA6Ly9zY2hlbWFzLm1pY3Jvc29mdC5jb20vd3MvMjAwOC8wNi9pZGVudGl0eS9jbGFpbXMvcm9sZSI6IkFQSVVzZXIiLCJuYmYiOjE3NDMwNTM3MzUsImV4cCI6MTkwMDczMzczNSwiaXNzIjoiYXBpLm9ybGV1LWVkdS5reiIsImF1ZCI6Ik9ybGV1Q2xpZW50In0.qRxm9c6GDS1pgtT4PkC3jT180MXDoB7ibVFlLXJv20k";

    public CertificateService(CertificateRepository certificateRepository) {
        this.certificateRepository = certificateRepository;
    }

    private float getTextWidth(String text, PdfFont font, float fontSize) {
        if (text == null || text.isEmpty()) return 0;
        return font.getWidth(text, fontSize);
    }

    private void showCenteredText(PdfCanvas canvas, String text, PdfFont font, float fontSize, float x, float y) {
        if (text == null || text.trim().isEmpty()) return;
        canvas.beginText()
                .setFontAndSize(font, fontSize)
                .moveText((x - getTextWidth(text, font, fontSize) / 2) + 130, y)
                .showText(text)
                .endText();
    }

    private String[] splitIntoMaxTwoLines(String text, int maxWordsPerLine) {
        if (text == null || text.trim().isEmpty()) {
            return new String[]{"-"};
        }
        String[] words = text.trim().split("\\s+");
        int totalWords = words.length;

        if (totalWords <= maxWordsPerLine) {
            return new String[]{text.trim()};
        }

        int half = (int) Math.ceil(totalWords / 2.0);
        StringBuilder line1 = new StringBuilder();
        StringBuilder line2 = new StringBuilder();

        for (int i = 0; i < totalWords; i++) {
            if (i < half) {
                if (line1.length() > 0) line1.append(" ");
                line1.append(words[i]);
            } else {
                if (line2.length() > 0) line2.append(" ");
                line2.append(words[i]);
            }
        }
        return new String[]{line1.toString(), line2.toString()};
    }

    private byte[] generateQRCodeBytes(String text) throws Exception {
        System.out.println("⚙️ [СЕРВИС] Генерация QR-кода для ссылки: " + text);
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        // Уменьшили габариты матрицы со 110 до 100, чтобы QR-код был компактнее и аккуратнее
        BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, 100, 100);
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", baos);
            return baos.toByteArray();
        }
    }

    @Transactional
    public byte[] generateCertificatePdf(User user, Subject subject, String lang, boolean useStamp) throws Exception {
        System.out.println("🏃‍♂️ [СЕРВИС] Метод generateCertificatePdf запущен.");

        Certificate certificate = certificateRepository.findByUserIdAndSubjectId(user.getId(), subject.getId())
                .orElse(new Certificate());

        if (certificate.getId() == null) {
            System.out.println("🆕 [СЕРВИС] Запись сертификата отсутствует. Создаем и выполняем интеграцию...");
            certificate.setUuid(UUID.randomUUID().toString());
            certificate.setUser(user);
            certificate.setSubject(subject);
            certificate.setIssuedAt(LocalDateTime.now());
            certificate.setLang(lang);

            // Сохраняем в БД, чтобы сгенерировался ID записи
            certificate = certificateRepository.save(certificate);

            // ИСПРАВЛЕНИЕ: Генерируем чистый порядковый номер без префиксов года и знаков № (как в боте)
            String generatedNum = String.valueOf(10000 + certificate.getId());
            certificate.setCertificateNumber(generatedNum);

            // Обновляем запись в БД с готовым номером
            certificate = certificateRepository.save(certificate);
            System.out.println("💾 [СЕРВИС] Сертификат успешно сохранен в PostgreSQL с номером: " + certificate.getCertificateNumber());

            try {
                DateTimeFormatter botDateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy");
                String startDate = certificate.getIssuedAt().toLocalDate().minusDays(14).format(botDateFormat);
                String endDate = certificate.getIssuedAt().toLocalDate().format(botDateFormat);

                String courseHours = subject.getHours() != null ? subject.getHours().toString() : "80";
                String progCode = subject.getProgramCode() != null ? subject.getProgramCode() : "PROG-DEFAULT";

                System.out.println("📡 [СЕРВИС] Запускаем метод отправки в Орлеу...");
                sendCertificateToOrleu(user.getFullName(), user.getIin(), endDate, startDate, certificate.getCertificateNumber(), courseHours, progCode, certificate.getIssuedAt().getYear());
            } catch (Exception e) {
                System.err.println("❌ [СЕРВИС] Ошибка вызова интеграции Өрлеу (продолжаем генерацию PDF): " + e.getMessage());
            }
        } else {
            System.out.println("📜 [СЕРВИС] Сертификат найден в БД. Перегенерация PDF файла для номера: " + certificate.getCertificateNumber());
        }

        String templateName = "templates/" + ("kk".equalsIgnoreCase(lang) ?
                (useStamp ? "KKYESSTAMP.pdf" : "KKNOSTAMP.pdf") :
                (useStamp ? "RUYESSTAMP.pdf" : "RUNOSTAMP.pdf"));

        System.out.println("📂 [СЕРВИС] Загрузка шаблона: " + templateName);
        ClassPathResource templateResource = new ClassPathResource(templateName);
        ClassPathResource fontResource = new ClassPathResource("templates/roboto.ttf");

        System.out.println("🛠️ [СЕРВИС] Инициализация iText Reader и Writer...");
        ByteArrayOutputStream resultOutputStream = new ByteArrayOutputStream();

        if (!templateResource.exists()) {
            throw new RuntimeException("Файл шаблона не найден в ресурсах: " + templateName);
        }
        if (!fontResource.exists()) {
            throw new RuntimeException("Файл шрифта roboto.ttf не найден в ресурсах!");
        }

        try (PdfReader reader = new PdfReader(templateResource.getInputStream());
             PdfWriter writer = new PdfWriter(resultOutputStream);
             PdfDocument pdfDoc = new PdfDocument(reader, writer)) {

            Document document = new Document(pdfDoc);
            System.out.println("🔤 [СЕРВИС] Чтение шрифта Roboto в байты...");
            byte[] fontBytes;
            try (InputStream is = fontResource.getInputStream()) {
                fontBytes = is.readAllBytes();
            }
            PdfFont font = PdfFontFactory.createFont(fontBytes, PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);

            System.out.println("🎨 [СЕРВИС] Получение холста страницы...");
            PdfPage page = pdfDoc.getFirstPage();
            PdfCanvas canvas = new PdfCanvas(page);

            float pageWidth = pdfDoc.getDefaultPageSize().getWidth();
            String formattedIssueDate = certificate.getIssuedAt().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));

            System.out.println("✍️ [СЕРВИС] Нанесение текста на холст...");
            // 1. Дата
            canvas.beginText().setFontAndSize(font, 16).moveText(620, 110).showText(formattedIssueDate).endText();

            // 2. ФИО
            showCenteredText(canvas, user.getFullName(), font, 24, pageWidth / 2, 305);

            // 3. Курс
            String titleText = (subject.getTitle() != null) ? subject.getTitle() : "Тестовый курс";
            String[] courseLines = splitIntoMaxTwoLines(titleText, 7);
            float courseY = 250;
            for (String line : courseLines) {
                showCenteredText(canvas, line, font, 17, pageWidth / 2, courseY);
                courseY -= 25;
            }

            // 4. Номер сертификата (ИСПРАВЛЕНИЕ: убран лишний префикс-пробел " ")
            canvas.beginText().setFontAndSize(font, 14).moveText(400, 361).showText(certificate.getCertificateNumber()).endText();

            System.out.println("📷 [СЕРВИС] Добавление QR-кода верификации государственного реестра...");

            String verificationUrl = BASE_PORTAL_URL + "?certnumber=" + certificate.getCertificateNumber() + "&iin=" + user.getIin();
            byte[] qrBytes = generateQRCodeBytes(verificationUrl);

            Image qrImage = new Image(ImageDataFactory.create(qrBytes));

            // ИСПРАВЛЕНИЕ КООРДИНАТ: Сдвинули по оси X влево (с 80 на 63), чтобы QR-код встал ровно по центру
            // левой области бланка и перестал налезать на надпись "Директор"
            qrImage.setFixedPosition(63, 65);
            document.add(qrImage);

            System.out.println("🔒 [СЕРВИС] Закрытие iText документа...");
            document.close();

            System.out.println("✨ [СЕРВИС] Генерация массива байт PDF успешно завершена.");
            return resultOutputStream.toByteArray();
        }
    }

    @Transactional
    public byte[] generateAppendixPdf(User user, Subject subject, boolean useStamp) throws Exception {
        System.out.println("🏃‍♂️ [СЕРВИС] Метод generateAppendixPdf запущен.");
        String templateName = "templates/" + (useStamp ? "APPFINALSTAMP.pdf" : "APP_BEZ_STAMP.pdf");

        ClassPathResource templateResource = new ClassPathResource(templateName);
        ClassPathResource fontResource = new ClassPathResource("templates/roboto.ttf");

        ByteArrayOutputStream resultOutputStream = new ByteArrayOutputStream();

        try (PdfReader reader = new PdfReader(templateResource.getInputStream());
             PdfWriter writer = new PdfWriter(resultOutputStream);
             PdfDocument pdfDoc = new PdfDocument(reader, writer)) {

            Document document = new Document(pdfDoc);
            byte[] fontBytes;
            try (InputStream is = fontResource.getInputStream()) {
                fontBytes = is.readAllBytes();
            }
            PdfFont font = PdfFontFactory.createFont(fontBytes, PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);

            PdfPage page = pdfDoc.getFirstPage();
            PdfCanvas canvas = new PdfCanvas(page);

            // Нанесение ФИО студента на бланк приложения
            canvas.beginText().setFontAndSize(font, 14).moveText(180, 565).showText(user.getFullName()).endText();

            document.close();
            return resultOutputStream.toByteArray();
        }
    }

    private void sendCertificateToOrleu(
            String fio, String iin, String endDate, String startDate,
            String certificateNumber, String hours, String programUniq, int year) {
        System.out.println("📤 [ОРЛЕУ СИНХРОНИЗАЦИЯ] Сборка JSON для отправки...");
        try {
            String[] nameParts = fio.split(" ");
            String surname = (nameParts.length > 0) ? nameParts[0] : "";
            String name = (nameParts.length > 1) ? nameParts[1] : "";
            String middleName = (nameParts.length > 2) ? nameParts[2] : "";

            int hh = (hours != null) ? Integer.parseInt(hours) : 0;

            DateTimeFormatter inputFormatter1 = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            DateTimeFormatter inputFormatter2 = DateTimeFormatter.ISO_LOCAL_DATE;
            DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

            String formattedStartDate = startDate.contains(".") ?
                    LocalDate.parse(startDate, inputFormatter1).format(outputFormatter) :
                    LocalDate.parse(startDate, inputFormatter2).format(outputFormatter);

            String formattedEndDate = endDate.contains(".") ?
                    LocalDate.parse(endDate, inputFormatter1).format(outputFormatter) :
                    LocalDate.parse(endDate, inputFormatter2).format(outputFormatter);

            Map<String, Object> certificateData = new LinkedHashMap<>();
            certificateData.put("surname", surname);
            certificateData.put("year", String.valueOf(year));
            certificateData.put("name", name);
            certificateData.put("middleName", middleName);
            certificateData.put("iin", iin);
            certificateData.put("startingDate", formattedStartDate);
            certificateData.put("endingDate", formattedEndDate);
            certificateData.put("certificateNumber", certificateNumber);
            certificateData.put("hours", hh);
            certificateData.put("courseQualTypeId", 2);
            certificateData.put("programmUnique", programUniq);

            List<Map<String, Object>> requestBodyList = Collections.singletonList(certificateData);

            ObjectMapper objectMapper = new ObjectMapper();
            String requestBody = objectMapper.writeValueAsString(requestBodyList);

            System.out.println("📤 [ОРЛЕУ СИНХРОНИЗАЦИЯ] Endpoint: " + ORLEU_API_URL + "\nТело запроса: " + requestBody);

            URL url = new URL(ORLEU_API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", AUTH_TOKEN);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = requestBody.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            System.out.println("🟢 [ОРЛЕУ СИНХРОНИЗАЦИЯ] Ответ государственного сервера: " + responseCode);
            conn.disconnect();

        } catch (Exception e) {
            System.err.println("❌ [ОРЛЕУ СИНХРОНИЗАЦИЯ] Сбой интеграционного HTTP запроса:");
            e.printStackTrace();
        }
    }
}
