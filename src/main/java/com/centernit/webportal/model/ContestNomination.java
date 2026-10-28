package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name = "portal_contest_nominations")
@Getter
@Setter
public class ContestNomination {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contest_id", nullable = false)
    private Contest contest;

    @Column(nullable = false, length = 300)
    private String titleRu;

    @Column(nullable = false, length = 300)
    private String titleKz;

    private int sortOrder;
}
