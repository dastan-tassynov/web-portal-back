package com.centernit.webportal.repository;

import com.centernit.webportal.model.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.centernit.webportal.model.OrleuSyncStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByUserIdAndSubjectId(Long userId, Long subjectId);

    /** Кого нужно (пере)отправить в Өрлеу. */
    @Query("select c.id from Certificate c where c.orleuStatus in :statuses "
            + "and (c.orleuAttempts is null or c.orleuAttempts < :maxAttempts) order by c.id")
    List<Long> findIdsForOrleuSync(@Param("statuses") Collection<OrleuSyncStatus> statuses,
                                   @Param("maxAttempts") int maxAttempts);

    @EntityGraph(attributePaths = {"user", "subject"})
    List<Certificate> findByOrleuStatusInOrderByIssuedAtDesc(Collection<OrleuSyncStatus> statuses);

    @EntityGraph(attributePaths = {"user", "subject"})
    List<Certificate> findByUserIdOrderByIssuedAtDesc(Long userId);

    List<Certificate> findByUserIdAndOrleuStatus(Long userId, OrleuSyncStatus status);

    long countByOrleuStatus(OrleuSyncStatus status);

    List<Certificate> findTop30ByOrleuStatusOrderByOrleuSentAtDesc(OrleuSyncStatus status);

    boolean existsByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "subject"})
    Optional<Certificate> findByUuid(String uuid);

    @EntityGraph(attributePaths = {"user", "subject"})
    Optional<Certificate> findByCertificateNumber(String certificateNumber);
}
