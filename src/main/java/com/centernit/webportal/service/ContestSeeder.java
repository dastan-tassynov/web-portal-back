package com.centernit.webportal.service;

import com.centernit.webportal.model.Contest;
import com.centernit.webportal.model.ContestNomination;
import com.centernit.webportal.repository.ContestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Один раз заводит фестиваль из Telegram-бота (15 номинаций, 10 000 тг),
 * чтобы раздел «Конкурсы» не был пустым. Создаётся выключенным: даты этапов
 * в боте были на март–апрель 2026 — обновите их в админке и включите.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContestSeeder implements ApplicationRunner {

    private static final String[][] NOMINATIONS = {
            {"Юный учёный", "Жас ғалым"},
            {"Юный поэт, писатель", "Жас ақын, жазушы"},
            {"Юный корреспондент, мобилограф", "Жас тілші/мобилограф"},
            {"Юный художник", "Жас суретші"},
            {"Юный скульптор", "Жас мүсінші"},
            {"Юный спортсмен", "Жас спортшы"},
            {"Юный актёр", "Жас актёр"},
            {"Юный танцор: «Звезда танцпола»", "Жас биші: «Би алаңының жұлдызы»"},
            {"Юный артист: «Голос школы»", "Жас әртіс: «Мектеп дауысы»"},
            {"Выставка декоративно-прикладного искусства «Умелые ручки»", "«Шебер қаламдар» сәндік-қолданбалы өнер"},
            {"Робототехника", "Робототехника"},
            {"Аэродизайн", "Аэродизайн"},
            {"Искусственный интеллект", "Жасанды интеллект"},
            {"Юный психолог «Моя концепция»", "Жас психолог «Менің тұжырымдамам»"},
            {"Оригинальный жанр", "Өзіндік жанр"},
    };

    private static final String DESCRIPTION_RU = "Этапы фестиваля:\n"
            + "1. Заочный приём работ участников: 01.03.2026 – 31.03.2026\n"
            + "2. Конкурсный отбор финалистов: 01.04.2026 – 09.04.2026\n"
            + "3. Итоговый фестиваль с участием финалистов: 10.04.2026\n\n"
            + "Участники: дошкольные организации, обучающиеся школ и колледжей, "
            + "педагоги и учащиеся организаций дополнительного и специального образования.\n\n"
            + "После оплаты отправьте конкурсные материалы и квитанцию на электронную почту.";

    private static final String DESCRIPTION_KZ = "Фестиваль кезеңдері:\n"
            + "1. Қатысушылардың жұмысын сырттай қабылдау: 01.03.2026 – 31.03.2026\n"
            + "2. Финалистерді анықтау үшін конкурстық іріктеу: 01.04.2026 – 09.04.2026\n"
            + "3. Финалистердің қатысуымен қорытынды фестиваль: 10.04.2026\n\n"
            + "Қатысушылар: мектепке дейінгі ұйымдар, мектеп және колледж білім алушылары, "
            + "қосымша және арнайы білім беру ұйымдары педагогтері мен оқушылар.\n\n"
            + "Төлемнен кейін конкурс материалдары мен түбіртекті электрондық поштаға жолдаңыз.";

    private final ContestRepository contestRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (contestRepository.count() > 0) {
            return;
        }
        Contest contest = new Contest();
        contest.setTitleRu("Фестиваль творчества");
        contest.setTitleKz("Шығармашылық фестивалі");
        contest.setDescriptionRu(DESCRIPTION_RU);
        contest.setDescriptionKz(DESCRIPTION_KZ);
        contest.setPrice(new BigDecimal("10000"));
        contest.setMaterialsEmail("damira.amarova.72@mail.ru, borbassova_aizhan@mail.ru");
        contest.setActive(false);
        contest.setCreatedAt(LocalDateTime.now(clock));
        for (int i = 0; i < NOMINATIONS.length; i++) {
            ContestNomination nomination = new ContestNomination();
            nomination.setContest(contest);
            nomination.setTitleRu(NOMINATIONS[i][0]);
            nomination.setTitleKz(NOMINATIONS[i][1]);
            nomination.setSortOrder(i);
            contest.getNominations().add(nomination);
        }
        contestRepository.save(contest);
        log.info("Seeded festival contest with {} nominations (inactive)", NOMINATIONS.length);
    }
}
