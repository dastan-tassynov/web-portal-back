package com.centernit.webportal.dto.course;

import com.centernit.webportal.model.Advertisement;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AdvertisementDTO {
    private final Long id;
    private final String title;
    private final String description;
    private final String linkUrl;
    private final String imageUrl;
    private final boolean active;
    private final LocalDateTime createdAt;

    public static AdvertisementDTO from(Advertisement ad) {
        return AdvertisementDTO.builder()
                .id(ad.getId())
                .title(ad.getTitle())
                .description(ad.getDescription())
                .linkUrl(ad.getLinkUrl())
                .imageUrl(ad.getImageUrl())
                .active(ad.isActive())
                .createdAt(ad.getCreatedAt())
                .build();
    }
}
