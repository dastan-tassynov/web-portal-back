package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "advertisements")
@Getter
@Setter
public class Advertisement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = true) // Теперь поле может быть пустым в БД
    private String title; // Заголовок рекламы (необязательно)

    @Column(length = 1000, nullable = true)
    private String description; // Текст объявления (необязательно)

    private String linkUrl; // Ссылка, куда перейдет юзер при клике на баннер
    private String imageUrl; // Путь к картинке баннера на сервере

    private boolean active = true; // Можно временно отключать баннер, не удаляя его
    private LocalDateTime createdAt = LocalDateTime.now();
}
