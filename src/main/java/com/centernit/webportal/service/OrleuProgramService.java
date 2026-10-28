package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.model.OrleuProgram;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.repository.OrleuProgramRepository;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Справочник программ Өрлеу: раз в сутки (и при старте) забираем GET /op и храним у себя — как бот.
 * Отсюда же группы каталога: курс с кодом из справочника попадает в группу своего предмета,
 * курс с «ручным» кодом, которого нет в Өрлеу, — в группу «Другие курсы».
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrleuProgramService {

    /** Ключ группы для курсов, код которых не найден в справочнике Өрлеу. */
    public static final String OTHER_GROUP = "OTHER";

    private final OrleuProgramRepository repository;
    private final OrleuClient orleuClient;
    private final AppProperties properties;
    private final Clock clock;

    /** Группа курса в каталоге: ключ и название на языке посетителя. */
    public static final class Group {
        private final String key;
        private final String title;

        Group(String key, String title) {
            this.key = key;
            this.title = title;
        }

        public String getKey() {
            return key;
        }

        public String getTitle() {
            return title;
        }
    }

    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        syncQuietly();
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void syncNightly() {
        syncQuietly();
    }

    /** Загрузить /op и обновить справочник. @return сколько программ получено. */
    @Transactional
    public int sync() {
        List<JsonNode> programs = orleuClient.programs();
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Long, OrleuProgram> existing = repository.findAll().stream()
                .collect(Collectors.toMap(OrleuProgram::getId, Function.identity()));
        int count = 0;
        for (JsonNode node : programs) {
            String code = text(node, "programmUniqueCode");
            if (!node.hasNonNull("programmId") || code == null) {
                continue;
            }
            long id = node.get("programmId").asLong();
            OrleuProgram program = existing.getOrDefault(id, new OrleuProgram());
            program.setId(id);
            program.setCode(code);
            program.setName(text(node, "programmName"));
            program.setSubjectId(node.hasNonNull("subjectId") ? node.get("subjectId").asLong() : null);
            program.setSubjectRu(text(node, "subjectName"));
            program.setSubjectKz(text(node, "subjectNamekz"));
            program.setDirectionRu(text(node, "directionName"));
            program.setDirectionKz(text(node, "directionNamekz"));
            program.setLevelRu(text(node, "levelName"));
            program.setLevelKz(text(node, "levelNamekz"));
            program.setEnabled(!node.has("programmEnabled") || node.get("programmEnabled").asBoolean(true));
            program.setSyncedAt(now);
            repository.save(program);
            count++;
        }
        log.info("Orleu programs synced: {}", count);
        return count;
    }

    @Transactional(readOnly = true)
    public List<OrleuProgram> all() {
        return repository.findAllByOrderBySubjectRuAscNameAsc();
    }

    /** Код программы → программа (без учёта регистра и пробелов по краям). */
    @Transactional(readOnly = true)
    public Map<String, OrleuProgram> byCode() {
        return repository.findAll().stream()
                .collect(Collectors.toMap(p -> normalize(p.getCode()), Function.identity(), (a, b) -> a));
    }

    /** В какую группу каталога попадает курс. */
    public static Group groupOf(Subject subject, Map<String, OrleuProgram> programs, Language language) {
        OrleuProgram program = subject.getProgramCode() == null ? null : programs.get(normalize(subject.getProgramCode()));
        if (program == null || !StringUtils.hasText(program.getSubjectRu())) {
            return new Group(OTHER_GROUP, null);
        }
        String key = program.getSubjectId() != null ? "S" + program.getSubjectId() : "S:" + normalize(program.getSubjectRu());
        String title = language == Language.KZ && StringUtils.hasText(program.getSubjectKz())
                ? program.getSubjectKz() : program.getSubjectRu();
        return new Group(key, title);
    }

    static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private void syncQuietly() {
        if (!properties.getOrleu().isEnabled()) {
            return;
        }
        try {
            sync();
        } catch (RuntimeException e) {
            log.warn("Orleu programs sync failed: {}", e.getMessage());
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText().strip();
        return text.isEmpty() ? null : text;
    }
}
