package com.centernit.webportal.dto.content;

import com.centernit.webportal.model.News;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

/** Новость в админке: оба языка. Используется и как запрос, и как ответ. */
@Data
public class AdminNewsDTO {
    private Long id;

    @NotBlank(message = "Укажите заголовок на русском")
    @Size(max = 300)
    private String titleRu;

    @Size(max = 300)
    private String titleKz;

    @Size(max = 50000)
    private String bodyRu;

    @Size(max = 50000)
    private String bodyKz;

    private String imageUrl;
    private LocalDateTime publishedAt;
    private boolean published = true;
    private long views;

    public static AdminNewsDTO from(News n) {
        AdminNewsDTO dto = new AdminNewsDTO();
        dto.setId(n.getId());
        dto.setTitleRu(n.getTitleRu());
        dto.setTitleKz(n.getTitleKz());
        dto.setBodyRu(n.getBodyRu());
        dto.setBodyKz(n.getBodyKz());
        dto.setImageUrl(n.getImageUrl());
        dto.setPublishedAt(n.getPublishedAt());
        dto.setPublished(n.isPublished());
        dto.setViews(n.getViews());
        return dto;
    }
}
