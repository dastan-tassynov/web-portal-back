package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.course.CertificateVerificationResponse;
import com.centernit.webportal.dto.course.MyCertificateDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ForbiddenException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.OrleuSyncStatus;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.Role;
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
import org.springframework.context.ApplicationEventPublisher;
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
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Выдача сертификатов и приложений к ним (PDF поверх шаблонов из resources/templates).
 * Координаты текста на бланке сохранены как были.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    /** Times New Roman — как в бланках и в Telegram-боте (кириллица и казахские буквы есть). */
    private static final String FONT = "templates/tnr.ttf";
    /** Середина строки «Фамилия, имя, отчество» на бланке приложения. */
    private static final float APPENDIX_NAME_CENTER_X = 459;

    private final CertificateRepository certificateRepository;
    private final CertificateNumbering numbering;
    private final BotCertificateRegistry botCertificates;
    private final UserCourseProgressRepository progressRepository;
    private final CourseAccessService accessService;
    private final LocalizedContentService localizedContent;
    private final ApplicationEventPublisher events;
    private final NotificationService notificationService;
    private final AppProperties properties;
    private final Clock clock;

    static final String SURVEY_REQUIRED = "Чтобы получить сертификат, заполните анкету слушателя (Кабинет → Анкета)";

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
                .orElseGet(() -> {
                    if (surveyMissing(user)) {
                        throw new BadRequestException(SURVEY_REQUIRED);
                    }
                    return issue(user, subject, language);
                });
    }

    /** Новый сертификат выдаётся только после анкеты (её пропускают лишь суперадминистраторы). */
    public static boolean surveyMissing(User user) {
        return user.getSurveyCompletedAt() == null && !user.hasRole(Role.ROLE_SUPERADMIN);
    }

    /** Сразу после анкеты — сертификаты за курсы, которые уже сданы (и отправка в Өрлеу). */
    @Transactional
    public void issueAfterSurvey(User user, Language language) {
        if (surveyMissing(user)) {
            return;
        }
        progressRepository.findByUserId(user.getId()).stream()
                .filter(UserCourseProgress::isCompleted)
                .forEach(progress -> ensureIssued(user, progress.getSubject(), language));
    }

    /**
     * Приложение к сертификату (модули программы и часы — в бланке): ФИО на строке «Фамилия, имя, отчество»,
     * дата выдачи и регистрационный номер — как в Telegram-боте.
     */
    @Transactional
    public byte[] generateAppendix(User user, Long subjectId, Language language, boolean useStamp) {
        Subject subject = requireCompletedCourse(user, subjectId);
        Certificate certificate = ensureIssued(user, subject, language);
        String template = "templates/" + (useStamp ? "APPFINALSTAMP.pdf" : "APP_BEZ_STAMP.pdf");
        try (PdfTemplate pdf = PdfTemplate.open(template)) {
            PdfCanvas canvas = pdf.canvas();
            String fullName = user.getFullName();
            if (fullName != null && !fullName.isBlank()) {
                text(canvas, pdf.font(), 14, APPENDIX_NAME_CENTER_X - pdf.font().getWidth(fullName, 14) / 2, 386, fullName);
            }
            text(canvas, pdf.font(), 14, 142, 105, certificate.getIssuedAt().format(DATE_FORMAT));
            text(canvas, pdf.font(), 14, 725, 105, certificate.getCertificateNumber());
            return pdf.finish();
        }
    }

    /** Мои сертификаты — все выданные, независимо от языка интерфейса и языка курса. */
    @Transactional(readOnly = true)
    public List<MyCertificateDTO> myCertificates(User user, Language language) {
        return certificateRepository.findByUserIdOrderByIssuedAtDesc(user.getId()).stream()
                .map(c -> MyCertificateDTO.builder()
                        .subjectId(c.getSubject().getId())
                        .courseTitle(localizedContent.subjectTitle(c.getSubject(), language))
                        .certificateNumber(c.getCertificateNumber())
                        .issuedAt(c.getIssuedAt().toLocalDate())
                        .hours(c.getSubject().getHours())
                        .score(progressRepository.findByUserIdAndSubjectId(user.getId(), c.getSubject().getId())
                                .map(UserCourseProgress::getLastScore).orElse(null))
                        .inRegistry(c.getOrleuStatus() == OrleuSyncStatus.SENT)
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Проверка подлинности. Принимает номер, напечатанный на сертификате («№ 10123», «10123»),
     * или служебный код из ссылки. По номеру (номера идут подряд) ФИО показывается сокращённо —
     * «Фамилия И. О.», чтобы перебором номеров нельзя было собрать список всех слушателей.
     */
    @Transactional(readOnly = true)
    public CertificateVerificationResponse verify(String code) {
        String value = code == null ? "" : code.trim();
        String number = certificateNumber(value);
        boolean byNumber = number != null;
        Certificate cert = (byNumber
                ? certificateRepository.findByCertificateNumber(number)
                : certificateRepository.findByUuid(value))
                .orElse(null);
        if (cert == null) {
            // Сертификаты, выданные Telegram-ботом, — в его базе
            return (byNumber ? botCertificates.find(number) : java.util.Optional.<BotCertificateRegistry.BotCertificate>empty())
                    .map(b -> new CertificateVerificationResponse("VALID", b.getNumber(), shortName(b.getFullName()),
                            b.getCourseTitle(), b.getIssuedAt(), null))
                    .orElseThrow(() -> new NotFoundException("Документ с данным кодом не найден в системе"));
        }
        Language language = Language.from(cert.getLang());
        String fullName = cert.getUser().getFullName();
        return new CertificateVerificationResponse(
                "VALID",
                cert.getCertificateNumber(),
                byNumber ? shortName(fullName) : fullName,
                localizedContent.subjectTitle(cert.getSubject(), language),
                cert.getIssuedAt().toLocalDate(),
                cert.getSubject().getHours());
    }

    /** Номер из ввода «№ 10 123», «N10123», «10123» → «10123»; не номер → null. */
    static String certificateNumber(String value) {
        String number = value.trim().replaceAll("(?i)^(№|no\\.?|n)\\s*", "").replaceAll("\\s+", "");
        return number.matches("\\d{1,12}") ? number : null;
    }

    /** «Иванов Иван Иванович» → «Иванов И. И.». */
    static String shortName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "";
        }
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder result = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            result.append(' ').append(Character.toUpperCase(parts[i].charAt(0))).append('.');
        }
        return result.toString();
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
        // Свой диапазон номеров сайта: 200001, 200002, … (у бота — с 10000)
        certificate.setCertificateNumber(numbering.next());
        certificate = certificateRepository.save(certificate);
        log.info("Certificate issued: number={}, user={}, subject={}",
                certificate.getCertificateNumber(), user.getId(), subject.getId());

        notificationService.notify(user, NotificationType.CERTIFICATE_ISSUED,
                localizedContent.subjectTitle(subject, language), "/profile/certificates");

        // В реестр Өрлеу — после коммита, в фоне (см. OrleuSyncTriggers)
        certificate.setOrleuStatus(properties.getOrleu().isEnabled() ? OrleuSyncStatus.PENDING : OrleuSyncStatus.SKIPPED);
        events.publishEvent(new OrleuSyncService.CertificateIssued(certificate.getId()));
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
