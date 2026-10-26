package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.student.EducationDocumentDTO;
import com.centernit.webportal.dto.student.ProfileDTO;
import com.centernit.webportal.dto.student.UpdateProfileRequest;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.EducationDocument;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.EducationDocumentRepository;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Анкета пользователя и документы об образовании. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileService {

    private static final int MAX_DOCUMENTS = 10;

    private final UserRepository userRepository;
    private final EducationDocumentRepository documentRepository;
    private final FileStorageService fileStorage;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ProfileDTO get(User user) {
        List<EducationDocument> documents = documentRepository.findByUserIdOrderByUploadedAtAsc(user.getId());
        String[] nameParts = nameParts(user);
        return ProfileDTO.builder()
                .email(user.getUsername())
                .iin(user.getIin())
                .lastName(nameParts[0])
                .firstName(nameParts[1])
                .middleName(nameParts[2])
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .region(user.getRegion())
                .position(user.getPosition())
                .workplace(user.getWorkplace())
                .documents(documents.stream().map(EducationDocumentDTO::from).collect(Collectors.toList()))
                .completeness(completeness(user, nameParts, documents.size()))
                .build();
    }

    @Transactional
    public ProfileDTO update(User detached, UpdateProfileRequest request) {
        User user = reload(detached);
        user.setLastName(request.getLastName().trim());
        user.setFirstName(request.getFirstName().trim());
        user.setMiddleName(trimToNull(request.getMiddleName()));
        // ФИО одной строкой нужно для сертификатов и реестра Өрлеу (порядок: Фамилия Имя Отчество)
        user.setFullName(Stream.of(user.getLastName(), user.getFirstName(), user.getMiddleName())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" ")));
        user.setPhoneNumber(trimToNull(request.getPhoneNumber()));
        user.setRegion(trimToNull(request.getRegion()));
        user.setPosition(trimToNull(request.getPosition()));
        user.setWorkplace(trimToNull(request.getWorkplace()));
        return get(user);
    }

    @Transactional
    public EducationDocumentDTO uploadDocument(User detached, MultipartFile file) {
        User user = reload(detached);
        if (documentRepository.countByUserId(user.getId()) >= MAX_DOCUMENTS) {
            throw new BadRequestException("Можно загрузить не больше " + MAX_DOCUMENTS + " документов");
        }
        Path stored = fileStorage.store(file, properties.getStorage().getUserFilesDir(),
                FileStorageService.DOCUMENT_EXTENSIONS, "application/pdf", "image/");

        EducationDocument document = new EducationDocument();
        document.setUser(user);
        document.setDisplayName(FileStorageService.displayName(file.getOriginalFilename()));
        document.setStoredPath(stored.toString());
        document.setContentType(file.getContentType());
        document.setSizeBytes(file.getSize());
        document.setUploadedAt(LocalDateTime.now(clock));
        return EducationDocumentDTO.from(documentRepository.save(document));
    }

    @Transactional
    public void deleteDocument(User user, Long documentId) {
        EducationDocument document = documentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new NotFoundException("Документ не найден"));
        documentRepository.delete(document);
        fileStorage.deleteQuietly(document.getStoredPath());
    }

    /** Владелец скачивает свой документ. Для админов — {@link #openAnyDocument}. */
    @Transactional(readOnly = true)
    public DocumentFile openOwnDocument(User user, Long documentId) {
        return toFile(documentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new NotFoundException("Документ не найден")));
    }

    @Transactional(readOnly = true)
    public DocumentFile openAnyDocument(Long documentId) {
        return toFile(documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Документ не найден")));
    }

    @Transactional(readOnly = true)
    public List<EducationDocumentDTO> documentsOf(Long userId) {
        return documentRepository.findByUserIdOrderByUploadedAtAsc(userId).stream()
                .map(EducationDocumentDTO::from).collect(Collectors.toList());
    }

    /** Процент заполнения: ФИО, регион, должность, место работы, документ. */
    static int completeness(User user, String[] nameParts, long documentCount) {
        boolean[] filled = {
                StringUtils.hasText(nameParts[0]),
                StringUtils.hasText(nameParts[1]),
                StringUtils.hasText(user.getIin()),
                StringUtils.hasText(user.getUsername()),
                StringUtils.hasText(user.getRegion()),
                StringUtils.hasText(user.getPosition()),
                StringUtils.hasText(user.getWorkplace()),
                documentCount > 0,
        };
        int count = 0;
        for (boolean f : filled) {
            if (f) count++;
        }
        return count * 100 / filled.length;
    }

    /**
     * Фамилия/имя/отчество. У старых пользователей заполнено только поле «ФИО» —
     * тогда разбиваем его по пробелам (Фамилия Имя Отчество).
     */
    static String[] nameParts(User user) {
        if (StringUtils.hasText(user.getLastName()) || StringUtils.hasText(user.getFirstName())) {
            return new String[]{user.getLastName(), user.getFirstName(), user.getMiddleName()};
        }
        String full = user.getFullName() == null ? "" : user.getFullName().trim();
        String[] parts = full.isEmpty() ? new String[0] : full.split("\\s+", 3);
        return new String[]{
                parts.length > 0 ? parts[0] : null,
                parts.length > 1 ? parts[1] : null,
                parts.length > 2 ? parts[2] : null
        };
    }

    private User reload(User user) {
        return userRepository.findById(user.getId())
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    private static DocumentFile toFile(EducationDocument document) {
        File file = Paths.get(document.getStoredPath()).toFile();
        if (!file.isFile()) {
            throw new NotFoundException("Файл не найден");
        }
        return new DocumentFile(new FileSystemResource(file), document.getDisplayName(),
                document.getContentType() != null ? document.getContentType() : "application/octet-stream");
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    @lombok.Value
    public static class DocumentFile {
        Resource resource;
        String name;
        String contentType;
    }
}
