package com.centernit.webportal.service;

import com.centernit.webportal.common.CourseRules;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.admin.AdminDirectionDTO;
import com.centernit.webportal.dto.admin.DirectionRequest;
import com.centernit.webportal.dto.admin.SubjectDetailsDTO;
import com.centernit.webportal.dto.admin.SubjectDetailsRequest;
import com.centernit.webportal.dto.course.CourseDetailDTO;
import com.centernit.webportal.dto.course.DirectionDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.CourseAuthor;
import com.centernit.webportal.model.Direction;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.SubjectTranslation;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.CourseAuthorRepository;
import com.centernit.webportal.repository.DirectionRepository;
import com.centernit.webportal.repository.LessonRepository;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Каталог: направления, публичная страница курса и её наполнение из админки. */
@Service
@RequiredArgsConstructor
public class CourseDetailsService {

    private final DirectionRepository directionRepository;
    private final SubjectRepository subjectRepository;
    private final CourseAuthorRepository authorRepository;
    private final LessonRepository lessonRepository;
    private final UserCourseProgressRepository progressRepository;
    private final LocalizedContentService localizedContent;
    private final CourseAccessService accessService;
    private final OrleuProgramService orleuPrograms;
    private final FileStorageService fileStorage;
    private final AppProperties properties;
    private final CourseScheduleService scheduleService;

    // ------------------------------------------------------------ публичное

    @Transactional(readOnly = true)
    public List<DirectionDTO> publicDirections(Language language) {
        return directionRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(d -> new DirectionDTO(d.getId(), title(d, language), d.getIcon(), subjectRepository.countByDirectionId(d.getId())))
                .filter(d -> d.getCourseCount() > 0)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CourseDetailDTO courseDetail(Long subjectId, Language language, Optional<User> viewer) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не найден"));
        if (subject.isHiddenFromCatalog()
                && viewer.map(user -> !user.isStaff() && !accessService.hasAccess(user, subject)).orElse(true)) {
            throw new NotFoundException("Курс не найден");
        }
        SubjectTranslation translation = localizedContent.subjectTranslations(List.of(subjectId), language).get(subjectId);
        int lessonCount = (int) lessonRepository.countBySubjectId(subjectId);
        OrleuProgramService.Group group = OrleuProgramService.groupOf(subject, orleuPrograms.byCode(), language);

        String objectives = translation != null && StringUtils.hasText(translation.getObjectives())
                ? translation.getObjectives() : subject.getObjectives();

        return CourseDetailDTO.builder()
                .id(subject.getId())
                .title(localizedContent.subjectTitle(subject, translation))
                .description(localizedContent.subjectDescription(subject, translation))
                .objectives(splitLines(objectives))
                .programCode(subject.getProgramCode())
                .directionId(subject.getDirection() != null ? subject.getDirection().getId() : null)
                .directionTitle(subject.getDirection() != null ? title(subject.getDirection(), language) : null)
                .groupKey(group.getKey())
                .groupTitle(group.getTitle())
                .hours(subject.getHours())
                .price(subject.getPrice())
                .free(subject.isFree())
                .lessonCount(lessonCount)
                .hasPlan(StringUtils.hasText(subject.getPlanPath()))
                .authors(authorRepository.findBySubjectIdOrderBySortOrderAscIdAsc(subjectId).stream()
                        .map(a -> new CourseDetailDTO.Author(a.getFullName(), a.getPosition()))
                        .collect(Collectors.toList()))
                .schedule(scheduleService.schedule(subjectId,
                        viewer.map(user -> user.isStaff() || accessService.hasAccess(user, subject)).orElse(false)))
                .hasPostCourse(StringUtils.hasText(subject.getPostCourseMaterials()))
                .viewer(viewer.map(user -> viewerInfo(user, subject, lessonCount)).orElse(null))
                .build();
    }

    @Transactional(readOnly = true)
    public Resource plan(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не найден"));
        if (!StringUtils.hasText(subject.getPlanPath())) {
            throw new NotFoundException("План курса не загружен");
        }
        File file = Paths.get(subject.getPlanPath()).toFile();
        if (!file.isFile()) {
            throw new NotFoundException("План курса не найден");
        }
        return new FileSystemResource(file);
    }

    // ------------------------------------------------------------ админка: направления

    @Transactional(readOnly = true)
    public List<AdminDirectionDTO> adminDirections() {
        return directionRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(d -> AdminDirectionDTO.from(d, subjectRepository.countByDirectionId(d.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public AdminDirectionDTO saveDirection(Long id, DirectionRequest request) {
        Direction direction = id == null ? new Direction()
                : directionRepository.findById(id).orElseThrow(() -> new NotFoundException("Направление не найдено"));
        direction.setTitleRu(request.getTitleRu().trim());
        direction.setTitleKz(request.getTitleKz().trim());
        direction.setIcon(StringUtils.hasText(request.getIcon()) ? request.getIcon().trim() : null);
        direction.setSortOrder(request.getSortOrder());
        Direction saved = directionRepository.save(direction);
        return AdminDirectionDTO.from(saved, id == null ? 0 : subjectRepository.countByDirectionId(saved.getId()));
    }

    @Transactional
    public void deleteDirection(Long id) {
        if (subjectRepository.countByDirectionId(id) > 0) {
            throw new ConflictException("В направлении есть курсы — сначала перенесите их в другое направление");
        }
        directionRepository.deleteById(id);
    }

    // ------------------------------------------------------------ админка: детали курса

    @Transactional(readOnly = true)
    public SubjectDetailsDTO subjectDetails(Long subjectId) {
        Subject subject = getSubject(subjectId);
        return toDetailsDto(subject);
    }

    @Transactional
    public SubjectDetailsDTO updateSubjectDetails(Long subjectId, SubjectDetailsRequest request) {
        Subject subject = getSubject(subjectId);
        subject.setDirection(request.getDirectionId() == null ? null
                : directionRepository.findById(request.getDirectionId())
                .orElseThrow(() -> new NotFoundException("Направление не найдено")));
        CourseRules.requireMinHours(request.getHours(), subject.isFree());
        subject.setHours(request.getHours());
        if (request.getPostCourseMaterials() != null) {
            subject.setPostCourseMaterials(StringUtils.hasText(request.getPostCourseMaterials())
                    ? request.getPostCourseMaterials().trim() : null);
        }
        if (request.getProgramCode() != null) {
            String code = request.getProgramCode().trim();
            if (code.isEmpty()) {
                throw new BadRequestException("Код программы Өрлеу не может быть пустым");
            }
            subject.setProgramCode(code);
        }
        subject.setObjectives(StringUtils.hasText(request.getObjectives()) ? request.getObjectives().trim() : null);

        authorRepository.deleteBySubjectId(subjectId);
        int order = 0;
        for (SubjectDetailsRequest.Author a : request.getAuthors()) {
            CourseAuthor author = new CourseAuthor();
            author.setSubject(subject);
            author.setFullName(a.getFullName().trim());
            author.setPosition(StringUtils.hasText(a.getPosition()) ? a.getPosition().trim() : null);
            author.setSortOrder(order++);
            authorRepository.save(author);
        }
        return toDetailsDto(subject);
    }

    @Transactional
    public void uploadPlan(Long subjectId, MultipartFile file) {
        Subject subject = getSubject(subjectId);
        Path stored = fileStorage.store(file, properties.getStorage().getCoursePlansDir(),
                FileStorageService.PDF_EXTENSIONS, "application/pdf");
        String previous = subject.getPlanPath();
        subject.setPlanPath(stored.toString());
        fileStorage.deleteQuietly(previous);
    }

    @Transactional
    public void deletePlan(Long subjectId) {
        Subject subject = getSubject(subjectId);
        fileStorage.deleteQuietly(subject.getPlanPath());
        subject.setPlanPath(null);
    }

    // ------------------------------------------------------------ helpers

    static String title(Direction direction, Language language) {
        return language == Language.KZ && StringUtils.hasText(direction.getTitleKz())
                ? direction.getTitleKz() : direction.getTitleRu();
    }

    static List<String> splitLines(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        return Arrays.stream(text.split("\\r?\\n"))
                .map(line -> line.replaceFirst("^\\s*(?:[-•*]|\\d+[.)])\\s*", "").trim())
                .filter(line -> !line.isEmpty())
                .collect(Collectors.toList());
    }

    private CourseDetailDTO.Viewer viewerInfo(User user, Subject subject, int lessonCount) {
        return progressRepository.findByUserIdAndSubjectId(user.getId(), subject.getId())
                .map(p -> new CourseDetailDTO.Viewer(true, true, p.isCompleted(),
                        StudentDashboardService.progressPercent(p, lessonCount)))
                .orElseGet(() -> new CourseDetailDTO.Viewer(accessService.hasAccess(user, subject), false, false, 0));
    }

    private SubjectDetailsDTO toDetailsDto(Subject subject) {
        return SubjectDetailsDTO.builder()
                .id(subject.getId())
                .programCode(subject.getProgramCode())
                .directionId(subject.getDirection() != null ? subject.getDirection().getId() : null)
                .hours(subject.getHours())
                .objectives(subject.getObjectives())
                .postCourseMaterials(subject.getPostCourseMaterials())
                .authors(authorRepository.findBySubjectIdOrderBySortOrderAscIdAsc(subject.getId()).stream()
                        .map(a -> {
                            SubjectDetailsRequest.Author dto = new SubjectDetailsRequest.Author();
                            dto.setFullName(a.getFullName());
                            dto.setPosition(a.getPosition());
                            return dto;
                        })
                        .collect(Collectors.toList()))
                .hasPlan(StringUtils.hasText(subject.getPlanPath()))
                .build();
    }

    private Subject getSubject(Long id) {
        return subjectRepository.findById(id).orElseThrow(() -> new NotFoundException("Курс не найден"));
    }
}
