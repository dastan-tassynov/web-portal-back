package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

/** Участник номинации. Номер участника — порядковый внутри номинации: 001, 002… */
@Entity
@Table(name = "portal_contest_entries", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "nomination_id"}),
        @UniqueConstraint(columnNames = {"nomination_id", "participant_number"})
})
@Getter
@Setter
public class ContestEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nomination_id", nullable = false)
    private ContestNomination nomination;

    @Column(name = "participant_number", nullable = false, length = 10)
    private String participantNumber;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private CourseOrder order;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
