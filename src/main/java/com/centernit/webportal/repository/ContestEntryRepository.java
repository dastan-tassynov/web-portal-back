package com.centernit.webportal.repository;

import com.centernit.webportal.model.ContestEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContestEntryRepository extends JpaRepository<ContestEntry, Long> {
    boolean existsByUserIdAndNominationId(Long userId, Long nominationId);

    Optional<ContestEntry> findByOrderId(Long orderId);

    long countByNominationId(Long nominationId);

    long countByNominationContestId(Long contestId);

    @Query("select e from ContestEntry e join fetch e.nomination n join fetch n.contest "
            + "where e.user.id = :userId order by e.createdAt desc")
    List<ContestEntry> findMine(@Param("userId") Long userId);

    @Query("select e from ContestEntry e join fetch e.user join fetch e.nomination n "
            + "where n.contest.id = :contestId order by n.sortOrder, e.participantNumber")
    List<ContestEntry> findByContest(@Param("contestId") Long contestId);
}
