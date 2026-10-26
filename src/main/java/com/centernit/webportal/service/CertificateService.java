package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.course.CertificateVerificationResponse;
import com.centernit.webportal.exception.ForbiddenException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.CertificateRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Выдача сертификатов и приложений к ним (PDF поверх шаблонов из resources/templates).
 * Координаты текста на бланке сохранены как были.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String FONT = "templates/roboto.ttf";
    private static final int CERTIFICATE_NUMBER_OFFSET = 10_000;
    private static final int DEFAULT_HOURS = 80;
    /** Обучение длится 2 недели: дата начала для реестра = дата выдачи − 14 дней. */
    private static final int COURSE_DURATION_DAYS = 14;

    private final CertificateRepository certificateRepository;
    private final UserCourseProgressRepository progressRepository;
    private final CourseAccessService accessService;
    private final LocalizedContentService localizedContent;
    private final OrleuClient orleuClient;
    private final NotificationService notificationService;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional
    public byte[] generateCertificate(User user, Long subjectId, Language language, boolean useStamp) {
        Subject subject = requireCompletedCourse(user, subjectId);
        Certificate certificate = ensureIssued(user, subject, language);

        String template = "templates/" + (language == Language.KZ
                ? (useStamp ? "KKYESSTAMP.pdf" : "KKNOSTAMP.pdf")
                : (useStamp ? "RUYESSTAMP.pdf" : "RUNOSTAMP.pdf"));
        String courseTitle = localizedContent.subjectTitle(subject, language);
        String verificationUrl = UriComponentsBuilder.fromHttpUrl(properties.getOrleu().getVerifyUrl())
                .queryParam("certnumber", certificate.getCertificateNumber())
                .queryParam("iin", user.getIin())
                .toUriString();

        try (PdfTemplate pdf = PdfTemplate.open(template)) {
            PdfCanvas canvas = pdf.canvas();
            float pageWidth = pdf.document().getDefaultPageSize().getWidth();

            text(canvas, pdf.font(), 16, 620, 110, certificate.getIssuedAt().format(DATE_FORMAT));
            centered(canvas, pdf.font(), 24, pageWidth / 2, 305, user.getFullName());
            float courseY = 250;
            for (String line : splitIntoTwoLines(courseTitle, 7)) {
                centered(canvas, pdf.font(), 17, pageWidth / 2, courseY, line);
                courseY -= 25;
            }
            text(canvas, pdf.font(), 14, 400, 361, certificate.getCertificateNumber());

            Image qr = new Image(ImageDataFactory.create(qrCode(verificationUrl)));
            qr.setFixedPosition(63, 65);
            pdf.layout().add(qr);
            return pdf.finish();
        }
    }

    /**
     * Регистрирует сертификат (номер + отправка в реестр Өрлеу), если его ещё нет.
     * Вызывается при успешной сдаче теста — раньше это делал фронтенд отдельным запросом.
     */
    @Transactional
    public Certificate ensureIssued(User user, Subject subject, Language language) {
        return certificateRepository.findByUserIdAndSubjectId(user.getId(), subject.getId())
                .orElseGet(() -> issue(user, subject, language));
    }

    @Transactional(readOnly = true)
    public byte[] generateAppendix(User user, Long subjectId, boolean useStamp) {
        requireCompletedCourse(user, subjectId);
        String template = "templates/" + (useStamp ? "APPFINALSTAMP.pdf" : "APP_BEZ_STAMP.pdf");
        try (PdfTemplate pdf = PdfTemplate.open(template)) {
            text(pdf.canvas(), pdf.font(), 14, 180, 565, user.getFullName());
            return pdf.finish();
        }
    }

    @Transactional(readOnly = true)
    public CertificateVerificationResponse verify(String uuid) {
        Certificate cert = certificateRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException("Документ с данным кодом не найден в системе"));
        Language language = Language.from(cert.getLang());
        return new CertificateVerificationResponse(
                "VALID",
                cert.getCertificateNumber(),
                cert.getUser().getFullName(),
                localizedContent.subjectTitle(cert.getSubject(), language),
                cert.getIssuedAt().toLocalDate());
    }

    private Subject requireCompletedCourse(User user, Long subjectId) {
        Subject subject = accessService.getSubject(subjectId);
        accessService.requireAccess(user, subject);
        boolean completed = progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                .map(UserCourseProgress::isCompleted)
                .orElse(false);
        if (!completed) {
            throw new ForbiddenException("Сертификат доступен после успешной сдачи теста");
        }
        return subject;
    }

    private Certificate issue(User user, Subject subject, Language language) {
        Certificate certificate = new Certificate();
        certificate.setUuid(UUID.randomUUID().toString());
        certificate.setUser(user);
        certificate.setSubject(subject);
        certificate.setIssuedAt(LocalDateTime.now(clock));
        certificate.setLang(language.uiCode());
        certificate = certificateRepository.save(certificate);
        // Номер выводится из ID, поэтому нужна вторая запись после получения ID
        certificate.setCertificateNumber(String.valueOf(CERTIFICATE_NUMBER_OFFSET + certificate.getId()));
        log.info("Certificate issued: number={}, user={}, subject={}",
                certificate.getCertificateNumber(), user.getId(), subject.getId());

        notificationService.notify(user, NotificationType.CERTIFICATE_ISSUED,
                localizedContent.subjectTitle(subject, language), "/profile/certificates");

        LocalDate end = certificate.getIssuedAt().toLocalDate();
        orleuClient.sendCertificate(new OrleuClient.CertificateRecord(
                user.getFullName(),
                user.getIin(),
                certificate.getCertificateNumber(),
                end.minusDays(COURSE_DURATION_DAYS),
                end,
                subject.getHours() != null ? subject.getHours() : DEFAULT_HOURS,
                subject.getProgramCode() != null ? subject.getProgramCode() : "PROG-DEFAULT"));
        return certificate;
    }

    // ------------------------------------------------------------------ PDF helpers

    private static void text(PdfCanvas canvas, PdfFont font, float size, float x, float y, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        canvas.beginText().setFontAndSize(font, size).moveText(x, y).showText(value).endText();
    }

    /** Центрирование со сдвигом +130 — так устроен бланк (левая колонка занята гербом и QR). */
    private static void centered(PdfCanvas canvas, PdfFont font, float size, float centerX, float y, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        float x = centerX - font.getWidth(value, size) / 2 + 130;
        text(canvas, font, size, x, y, value);
    }

    static String[] splitIntoTwoLines(String text, int maxWordsPerLine) {
        if (text == null || text.isBlank()) {
            return new String[]{"-"};
        }
        String[] words = text.trim().split("\\s+");
        if (words.length <= maxWordsPerLine) {
            return new String[]{text.trim()};
        }
        int half = (int) Math.ceil(words.length / 2.0);
        return new String[]{
                String.join(" ", java.util.Arrays.copyOfRange(words, 0, half)),
                String.join(" ", java.util.Arrays.copyOfRange(words, half, words.length))
        };
    }

    private static byte[] qrCode(String text) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 100, 100);
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Не удалось сгенерировать QR-код", e);
        }
    }

    /** Открытый шаблон PDF + встроенный шрифт. Закрывается через try-with-resources. */
    private static final class PdfTemplate implements AutoCloseable {
        private final ByteArrayOutputStream output;
        private final PdfDocument document;
        private final Document layout;
        private final PdfFont font;
        private final PdfCanvas canvas;
        private boolean closed;

        private PdfTemplate(ByteArrayOutputStream output, PdfDocument document, PdfFont font) {
            this.output = output;
            this.document = document;
            this.layout = new Document(document);
            this.font = font;
            this.canvas = new PdfCanvas(document.getFirstPage());
        }

        static PdfTemplate open(String templatePath) {
            ClassPathResource template = new ClassPathResource(templatePath);
            ClassPathResource fontResource = new ClassPathResource(FONT);
            if (!template.exists() || !fontResource.exists()) {
                throw new IllegalStateException("Не найден шаблон или шрифт: " + templatePath);
            }
            try (InputStream fontStream = fontResource.getInputStream()) {
                byte[] fontBytes = fontStream.readAllBytes();
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                PdfDocument document = new PdfDocument(new PdfReader(template.getInputStream()), new PdfWriter(output));
                PdfFont font = PdfFontFactory.createFont(fontBytes, PdfEncodings.IDENTITY_H,
                        PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
                return new PdfTemplate(output, document, font);
            } catch (IOException e) {
                throw new UncheckedIOException("Не удалось открыть шаблон " + templatePath, e);
            }
        }

        PdfDocument document() {
            return document;
        }

        Document layout() {
            return layout;
        }

        PdfFont font() {
            return font;
        }

        PdfCanvas canvas() {
            return canvas;
        }

        /** Закрывает документ и возвращает готовый PDF. */
        byte[] finish() {
            close();
            return output.toByteArray();
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                layout.close();
            }
        }
    }
}
