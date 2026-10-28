package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Анкета слушателя — те же вопросы, что задавал Telegram-бот перед началом обучения.
 * Вопросы с вариантами хранят в ответе ключ варианта (стабилен при правке текста),
 * «Другое» — свободный текст.
 */
public final class SurveyDefinition {

    /** Пользовательское соглашение (ссылка из бота). */
    public static final String AGREEMENT_URL =
            "https://drive.google.com/file/d/1bThgKftLflMipcQIawaUkkuphAOodDG6/view?usp=sharing";

    private static final List<Option> YEARS = IntStream.rangeClosed(Year.now().getValue() - 4, Year.now().getValue())
            .mapToObj(year -> new Option(String.valueOf(year), String.valueOf(year), String.valueOf(year)))
            .collect(Collectors.toList());

    public static final List<Question> QUESTIONS = List.of(
            text("location", "Пожалуйста, укажите район (город):", "Өтінеміз, аудан (қала) атауын көрсетіңіз:", "region"),
            text("workplace", "Пожалуйста, укажите место работы (адрес):", "Өтінеміз, жұмыс орнын (мекенжайын) көрсетіңіз:", "workplace"),
            text("position", "Пожалуйста, укажите вашу должность:", "Өтінеміз, лауазымыңызды көрсетіңіз:", "position"),
            text("experience", "Пожалуйста, укажите общий педагогический стаж:", "Өтінеміз, жалпы педагогикалық өтіліңізді көрсетіңіз:", null),
            text("current_experience", "Пожалуйста, укажите стаж работы в данной должности:", "Өтінеміз, осы лауазымдағы еңбек өтіліңізді көрсетіңіз:", null),
            text("qualification", "Пожалуйста, укажите вашу квалификационную категорию:", "Өтінеміз, біліктілік категорияңызды көрсетіңіз:", null),
            text("age", "Пожалуйста, укажите ваш возраст:", "Өтінеміз, жасыңызды көрсетіңіз:", null),
            choice("goal", "Какова цель вашего обучения?", "Сіздің оқыту мақсатыңыз қандай?", true, List.of(
                    opt("goal1", "Участие в инновационной деятельности", "Инновациялық қызметке қатысу"),
                    opt("goal2", "Потребность в повышении компетенции", "Кәсіби дағдыларды жетілдіру қажеттілігі"),
                    opt("goal3", "Прохождение аттестации", "Аттестациядан өту"),
                    opt("goal4", "Смена специализации", "Мамандандыруды өзгерту"),
                    opt("goal5", "Обмен опытом с коллегами", "Әріптестермен тәжірибе алмасу"),
                    opt("goal6", "Изучение новых образовательных технологий", "Жаңа білім беру технологияларын зерттеу"),
                    opt("goal7", "Изучение организации экзаменов (полиязычие, 12-летнее образование и т.д.)", "Емтихан ұйымдастыруды зерттеу (көптілділік, 12 жылдық білім және т.б.)"))),
            choice("last_training", "Когда вы в последний раз проходили курсы повышения квалификации?", "Соңғы рет біліктілікті арттыру курстарынан қашан өттіңіз?", true, YEARS),
            choice("learning_methods", "Какие формы обучения, на Ваш взгляд, наиболее продуктивны?", "Сіздің ойыңызша, оқытудың қандай түрлері ең тиімді?", false, List.of(
                    opt("method_experiment", "Учебный эксперимент", "Оқу эксперименті"),
                    opt("method_workshop", "Творческая мастерская, мастер-класс", "Шығармашылық шеберхана, мастер-класс"),
                    opt("method_practice", "Практическая работа", "Практикалық жұмыс"),
                    opt("method_interactive", "Интерактивные методы обучения", "Интерактивті оқыту әдістері"),
                    opt("method_case", "Анализ конкретных ситуаций (кейс-метод)", "Нақты жағдайларды талдау (кейс-әдіс)"),
                    opt("method_training", "Тренинг", "Тренинг"),
                    opt("method_project", "Проектная деятельность", "Жобалық жұмыс"),
                    opt("method_discussion", "Дискуссия, круглый стол", "Пікірталас, дөңгелек үстел"))),
            choice("it_skills", "Какой у вас уровень владения ИКТ?", "Сіздің ИКТ деңгейіңіз қандай?", false, List.of(
                    opt("it_skill_high", "Высокий уровень", "Жоғары деңгей"),
                    opt("it_skill_medium", "Средний уровень", "Орта деңгей"),
                    opt("it_skill_low", "Низкий уровень", "Төмен деңгей"),
                    opt("it_skill_none", "Совсем не владею", "Мүлдем білмеймін"))),
            choice("it_usage", "Какие ИКТ-технологии вы используете в работе?", "Жұмыста қандай ИКТ технологияларды қолданасыз?", true, List.of(
                    opt("it_usage_online_courses", "Дистанционное обучение", "Қашықтықтан оқыту"),
                    opt("it_usage_digital_resources", "Цифровые образовательные ресурсы", "Сандық білім беру ресурстары"),
                    opt("it_usage_forum", "Интернет-форум", "Интернет-форум"),
                    opt("it_usage_smartboard", "Интерактивная доска", "Интерактивті тақта"),
                    opt("it_usage_online_lessons", "Открытые уроки в режиме онлайн", "Онлайн режиміндегі ашық сабақтар"),
                    opt("it_usage_online_conferences", "Конференции, семинары в режиме онлайн", "Онлайн конференциялар, семинарлар"),
                    opt("it_usage_e_books", "Электронные учебники", "Электронды оқулықтар"))),
            choice("challenges", "В каких направлениях у вас есть трудности?", "Қандай бағыттарда қиындықтар бар?", false, List.of(
                    opt("challenge_monitoring", "По мониторингу", "Мониторинг бойынша"),
                    opt("challenge_research", "По исследовательским работам", "Зерттеу жұмыстары бойынша"),
                    opt("challenge_legal", "По юридическим вопросам", "Заң мәселелері бойынша"),
                    opt("challenge_financial", "По финансовым вопросам", "Қаржылық мәселелер бойынша"),
                    opt("challenge_pedagogical", "По педагогическому анализу", "Педагогикалық талдау бойынша"),
                    opt("challenge_management", "По управленческим вопросам", "Басқару мәселелері бойынша"),
                    opt("challenge_methodology", "По научно-методическим вопросам", "Ғылыми-әдістемелік мәселелер бойынша"),
                    opt("challenge_planning", "По планированию", "Жоспарлау бойынша"),
                    opt("challenge_information", "По информационным вопросам", "Ақпараттық мәселелер бойынша"),
                    opt("challenge_organizational", "По организационно-педагогическим вопросам", "Ұйымдастырушылық-педагогикалық мәселелер бойынша"))),
            choice("info_sources", "Где вы узнаете об инновационных подходах в образовании?", "Білім берудегі инновациялық тәсілдер туралы қайдан білесіз?", false, List.of(
                    opt("source_kazakhstan_journals", "Научно-методические издания РК", "ҚР ғылыми-әдістемелік басылымдары"),
                    opt("source_school_service", "Научно-методическая служба школы", "Мектептің ғылыми-әдістемелік қызметі"),
                    opt("source_regional_methodology", "Методический кабинет района/области", "Аудан/облыстық әдістемелік кабинет"),
                    opt("source_online", "Интернет-ресурсы", "Интернет ресурстары"),
                    opt("source_training_courses", "Курсы повышения квалификации", "Біліктілікті арттыру курстары"),
                    opt("source_foreign_journals", "Научно-методические издания СНГ, зарубежья", "ТМД мен шетелдің ғылыми-әдістемелік басылымдары"))),
            choice("practical_help", "Какую практическую помощь или рекомендации вы хотели бы получить на курсах?", "Курстарда қандай практикалық көмек немесе ұсыныстар алғыңыз келеді?", false, List.of(
                    opt("help_consultations", "Консультации по проблемам", "Мәселелер бойынша кеңестер"),
                    opt("help_international_experience", "Информация о международном опыте", "Халықаралық тәжірибе туралы ақпарат")))
    );

    private SurveyDefinition() {
    }

    public static Optional<Question> find(String key) {
        return QUESTIONS.stream().filter(q -> q.getKey().equals(key)).findFirst();
    }

    private static Question text(String key, String ru, String kz, String prefill) {
        return new Question(key, ru, kz, false, Collections.emptyList(), false, prefill);
    }

    private static Question choice(String key, String ru, String kz, boolean allowOther, List<Option> options) {
        return new Question(key, ru, kz, true, new ArrayList<>(options), allowOther, null);
    }

    private static Option opt(String key, String ru, String kz) {
        return new Option(key, ru, kz);
    }

    @Getter
    @AllArgsConstructor
    public static class Question {
        private final String key;
        private final String textRu;
        private final String textKz;
        private final boolean choice;
        private final List<Option> options;
        private final boolean allowOther;
        /** Поле профиля для подстановки: region / workplace / position. */
        private final String prefillFrom;

        public String text(Language language) {
            return language == Language.KZ ? textKz : textRu;
        }

        /** Ответ для отчёта: текст варианта по-русски или сам ответ («Другое»). */
        public String readable(String answer) {
            return options.stream().filter(o -> o.getKey().equals(answer)).map(Option::getRu).findFirst().orElse(answer);
        }

        public boolean isOption(String answer) {
            return options.stream().anyMatch(o -> o.getKey().equals(answer));
        }
    }

    @Getter
    @AllArgsConstructor
    public static class Option {
        private final String key;
        private final String ru;
        private final String kz;

        public String label(Language language) {
            return language == Language.KZ ? kz : ru;
        }
    }
}
