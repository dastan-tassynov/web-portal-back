package com.centernit.webportal.dto.content;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** Новость на языке читателя. body = null в списке (только в карточке новости). */
@Getter
@Builder
public class NewsDTO {
    private final Long id;
    private final String title;
    private final String body;
    private final String imageUrl;
    private final LocalDateTime publishedAt;
    private final long views;
}
