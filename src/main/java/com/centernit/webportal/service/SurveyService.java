package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.survey.SubmitSurveyRequest;
import com.centernit.webportal.dto.survey.SurveyDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.SurveyAnswer;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.SurveyAnswerRepository;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Анкета студента: обязательна перед первым курсом (как в Telegram-боте). */
@Slf4j
@Service
@RequiredArgsConstructor
public class SurveyService {

    private static final int MAX_ANSWER = 1000;

    private final SurveyAnswerRepository answerRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    private final CertificateService certificateService;

    @Transactional(readOnly = true)
    public SurveyDTO get(User user, Language language) {
        Map<String, String> answers = answerRepository.findByUserId(user.getId()).stream()
                .collect(Collectors.toMap(SurveyAnswer::getQuestionKey, SurveyAnswer::getAnswer, (a, b) -> b, LinkedHashMap::new));
        // подстановка из профиля для ещё не отвеченных вопросов
        for (SurveyDefinition.Question q : SurveyDefinition.QUESTIONS) {
            if (!answers.containsKey(q.getKey()) && q.getPrefillFrom() != null) {
                String value = profileValue(user, q.getPrefillFrom());
                if (StringUtils.hasText(value)) {
                    answers.put(q.getKey(), value);
                }
            }
        }
        List<SurveyDTO.Question> questions = SurveyDefinition.QUESTIONS.stream()
                .map(q -> new SurveyDTO.Question(q.getKey(), q.text(language), q.isChoice(), q.isAllowOther(),
                        q.getOptions().stream()
                                .map(o -> new SurveyDTO.Option(o.getKey(), o.label(language)))
                                .collect(Collectors.toList())))
                .collect(Collectors.toList());
        return SurveyDTO.builder()
                .completed(user.getSurveyCompletedAt() != null)
                .agreementUrl(SurveyDefinition.AGREEMENT_URL)
                .questions(questions)
                .answers(answers)
                .build();
    }

    @Transactional
    public SurveyDTO submit(User detached, SubmitSurveyRequest request, Language language) {
        User user = userRepository.findById(detached.getId())
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        Map<String, String> cleaned = validate(request.getAnswers());

        Map<String, SurveyAnswer> existing = answerRepository.findByUserId(user.getId()).stream()
                .collect(Collectors.toMap(SurveyAnswer::getQuestionKey, Function.identity(), (a, b) -> a));
        List<SurveyAnswer> toSave = new ArrayList<>();
        cleaned.forEach((key, value) -> {
            SurveyAnswer answer = existing.get(key);
            if (answer == null) {
                answer = new SurveyAnswer();
                answer.setUser(user);
                answer.setQuestionKey(key);
            }
            answer.setAnswer(value);
            toSave.add(answer);
        });
        answerRepository.saveAll(toSave);
        if (user.getSurveyCompletedAt() == null) {
            user.setSurveyCompletedAt(LocalDateTime.now(clock));
        }
        log.info("Survey submitted: user={}", user.getId());
        certificateService.issueAfterSurvey(user, language);
        return get(user, language);
    }

    /** Все вопросы обязательны; у вопросов с вариантами — вариант из списка или «Другое», если разрешено. */
    static Map<String, String> validate(Map<String, String> raw) {
        Map<String, String> result = new LinkedHashMap<>();
        for (SurveyDefinition.Question q : SurveyDefinition.QUESTIONS) {
            String value = raw == null ? null : raw.get(q.getKey());
            value = value == null ? "" : value.trim();
            if (value.isEmpty()) {
                throw new BadRequestException("Ответьте на вопрос: " + q.getTextRu());
            }
            if (value.length() > MAX_ANSWER) {
                value = value.substring(0, MAX_ANSWER);
            }
            if (q.isChoice() && !q.isOption(value) && !q.isAllowOther()) {
                throw new BadRequestException("Выберите вариант ответа: " + q.getTextRu());
            }
            result.put(q.getKey(), value);
        }
        return result;
    }

    /** Excel: строка на пользователя, столбец на вопрос. */
    @Transactional(readOnly = true)
    public byte[] report() {
        Map<Long, Map<String, String>> byUser = new LinkedHashMap<>();
        Map<Long, User> users = new LinkedHashMap<>();
        for (SurveyAnswer a : answerRepository.findAllWithUsers()) {
            users.putIfAbsent(a.getUser().getId(), a.getUser());
            byUser.computeIfAbsent(a.getUser().getId(), id -> new LinkedHashMap<>()).put(a.getQuestionKey(), a.getAnswer());
        }

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Анкета");
            Font bold = workbook.createFont();
            bold.setBold(true);
            var headerStyle = workbook.createCellStyle();
            headerStyle.setFont(bold);
            headerStyle.setWrapText(true);

            Row header = sheet.createRow(0);
            List<String> titles = new ArrayList<>(List.of("ФИО", "ИИН", "E-mail", "Телефон"));
            SurveyDefinition.QUESTIONS.forEach(q -> titles.add(q.getTextRu()));
            for (int i = 0; i < titles.size(); i++) {
                var cell = header.createCell(i);
                cell.setCellValue(titles.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, i < 4 ? 7000 : 9000);
            }

            int rowIndex = 1;
            for (Map.Entry<Long, Map<String, String>> entry : byUser.entrySet()) {
                User user = users.get(entry.getKey());
                Row row = sheet.createRow(rowIndex++);
                int col = 0;
                row.createCell(col++).setCellValue(nullToEmpty(user.getFullName()));
                row.createCell(col++).setCellValue(nullToEmpty(user.getIin()));
                row.createCell(col++).setCellValue(nullToEmpty(user.getUsername()));
                row.createCell(col++).setCellValue(nullToEmpty(user.getPhoneNumber()));
                for (SurveyDefinition.Question q : SurveyDefinition.QUESTIONS) {
                    String answer = entry.getValue().get(q.getKey());
                    row.createCell(col++).setCellValue(answer == null ? "" : q.readable(answer));
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String profileValue(User user, String field) {
        switch (field) {
            case "region":
                return user.getRegion();
            case "workplace":
                return user.getWorkplace();
            case "position":
                return user.getPosition();
            default:
                return null;
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
