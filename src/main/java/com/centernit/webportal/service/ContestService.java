package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.contest.AdminContestDTO;
import com.centernit.webportal.dto.contest.ContestDTO;
import com.centernit.webportal.dto.contest.ContestEntryAdminDTO;
import com.centernit.webportal.dto.contest.ContestRequest;
import com.centernit.webportal.dto.contest.MyContestEntryDTO;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Contest;
import com.centernit.webportal.model.ContestEntry;
import com.centernit.webportal.model.ContestNomination;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.ContestEntryRepository;
import com.centernit.webportal.repository.ContestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Конкурсы: витрина, «Мои конкурсы», управление в админке. Оплата — в {@link PaymentService}. */
@Service
@RequiredArgsConstructor
public class ContestService {

    private final ContestRepository contestRepository;
    private final ContestEntryRepository entryRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ContestDTO> active(Language language, Optional<User> viewer) {
        Set<Long> joined = viewer.map(this::joinedNominationIds).orElse(Set.of());
        return contestRepository.findByActiveTrueOrderByCreatedAtDesc().stream()
                .map(contest -> toDto(contest, language, joined))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ContestDTO get(Long id, Language language, Optional<User> viewer) {
        Contest contest = getContest(id);
        if (!contest.isActive() && viewer.map(u -> !u.isStaff()).orElse(true)) {
            throw new NotFoundException("Конкурс не найден");
        }
        return toDto(contest, language, viewer.map(this::joinedNominationIds).orElse(Set.of()));
    }

    @Transactional(readOnly = true)
    public List<MyContestEntryDTO> mine(User user, Language language) {
        return entryRepository.findMine(user.getId()).stream()
                .map(entry -> {
                    ContestNomination nomination = entry.getNomination();
                    Contest contest = nomination.getContest();
                    return MyContestEntryDTO.builder()
                            .id(entry.getId())
                            .contestId(contest.getId())
                            .contestTitle(pick(language, contest.getTitleRu(), contest.getTitleKz()))
                            .nominationTitle(pick(language, nomination.getTitleRu(), nomination.getTitleKz()))
                            .participantNumber(entry.getParticipantNumber())
                            .materialsEmail(contest.getMaterialsEmail())
                            .createdAt(entry.getCreatedAt())
                            .build();
                })
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ админка

    @Transactional(readOnly = true)
    public List<AdminContestDTO> adminList() {
        return contestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toAdminDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public AdminContestDTO create(ContestRequest request) {
        Contest contest = new Contest();
        contest.setCreatedAt(LocalDateTime.now(clock));
        apply(contest, request);
        return toAdminDto(contestRepository.save(contest));
    }

    @Transactional
    public AdminContestDTO update(Long id, ContestRequest request) {
        Contest contest = getContest(id);
        apply(contest, request);
        return toAdminDto(contest);
    }

    @Transactional
    public void delete(Long id) {
        Contest contest = getContest(id);
        if (entryRepository.countByNominationContestId(id) > 0) {
            throw new ConflictException("В конкурсе уже есть участники — его можно только выключить");
        }
        contestRepository.delete(contest);
    }

    @Transactional(readOnly = true)
    public List<ContestEntryAdminDTO> entries(Long contestId) {
        getContest(contestId);
        return entryRepository.findByContest(contestId).stream()
                .map(this::toEntryDto)
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ helpers

    private void apply(Contest contest, ContestRequest request) {
        contest.setTitleRu(request.getTitleRu().trim());
        contest.setTitleKz(request.getTitleKz().trim());
        contest.setDescriptionRu(trimToNull(request.getDescriptionRu()));
        contest.setDescriptionKz(trimToNull(request.getDescriptionKz()));
        contest.setPrice(request.getPrice());
        contest.setMaterialsEmail(trimToNull(request.getMaterialsEmail()));
        contest.setActive(request.isActive());

        Map<Long, ContestRequest.NominationRequest> requested = request.getNominations().stream()
                .filter(n -> n.getId() != null)
                .collect(Collectors.toMap(ContestRequest.NominationRequest::getId, Function.identity(), (a, b) -> a));

        // удалённые номинации: нельзя, если там уже есть участники
        for (Iterator<ContestNomination> it = contest.getNominations().iterator(); it.hasNext(); ) {
            ContestNomination existing = it.next();
            if (!requested.containsKey(existing.getId())) {
                if (entryRepository.countByNominationId(existing.getId()) > 0) {
                    throw new ConflictException("Номинацию «" + existing.getTitleRu() + "» нельзя удалить: в ней есть участники");
                }
                it.remove();
            }
        }
        Map<Long, ContestNomination> byId = contest.getNominations().stream()
                .collect(Collectors.toMap(ContestNomination::getId, Function.identity()));

        int order = 0;
        for (ContestRequest.NominationRequest item : request.getNominations()) {
            ContestNomination nomination = item.getId() != null ? byId.get(item.getId()) : null;
            if (nomination == null) {
                nomination = new ContestNomination();
                nomination.setContest(contest);
                contest.getNominations().add(nomination);
            }
            nomination.setTitleRu(item.getTitleRu().trim());
            nomination.setTitleKz(item.getTitleKz().trim());
            nomination.setSortOrder(order++);
        }
    }

    private Set<Long> joinedNominationIds(User user) {
        return entryRepository.findMine(user.getId()).stream()
                .map(e -> e.getNomination().getId())
                .collect(Collectors.toSet());
    }

    private ContestDTO toDto(Contest contest, Language language, Set<Long> joined) {
        return ContestDTO.builder()
                .id(contest.getId())
                .title(pick(language, contest.getTitleRu(), contest.getTitleKz()))
                .description(pick(language, contest.getDescriptionRu(), contest.getDescriptionKz()))
                .price(contest.getPrice())
                .materialsEmail(contest.getMaterialsEmail())
                .active(contest.isActive())
                .nominations(contest.getNominations().stream()
                        .map(n -> new ContestDTO.Nomination(n.getId(),
                                pick(language, n.getTitleRu(), n.getTitleKz()), joined.contains(n.getId())))
                        .collect(Collectors.toList()))
                .build();
    }

    private AdminContestDTO toAdminDto(Contest contest) {
        List<AdminContestDTO.Nomination> nominations = contest.getNominations().stream()
                .map(n -> new AdminContestDTO.Nomination(n.getId(), n.getTitleRu(), n.getTitleKz(),
                        n.getId() == null ? 0 : entryRepository.countByNominationId(n.getId())))
                .collect(Collectors.toList());
        return AdminContestDTO.builder()
                .id(contest.getId())
                .titleRu(contest.getTitleRu())
                .titleKz(contest.getTitleKz())
                .descriptionRu(contest.getDescriptionRu())
                .descriptionKz(contest.getDescriptionKz())
                .price(contest.getPrice())
                .materialsEmail(contest.getMaterialsEmail())
                .active(contest.isActive())
                .entriesCount(nominations.stream().mapToLong(AdminContestDTO.Nomination::getEntriesCount).sum())
                .nominations(nominations)
                .build();
    }

    private ContestEntryAdminDTO toEntryDto(ContestEntry entry) {
        User user = entry.getUser();
        return ContestEntryAdminDTO.builder()
                .id(entry.getId())
                .nominationTitle(entry.getNomination().getTitleRu())
                .participantNumber(entry.getParticipantNumber())
                .fullName(user.getDisplayName())
                .email(user.getUsername())
                .phone(user.getPhoneNumber())
                .createdAt(entry.getCreatedAt())
                .build();
    }

    private Contest getContest(Long id) {
        return contestRepository.findById(id).orElseThrow(() -> new NotFoundException("Конкурс не найден"));
    }

    /** Казахский текст, если он заполнен, иначе русский — и наоборот. */
    static String pick(Language language, String ru, String kz) {
        if (language == Language.KZ) {
            return StringUtils.hasText(kz) ? kz : ru;
        }
        return StringUtils.hasText(ru) ? ru : kz;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
