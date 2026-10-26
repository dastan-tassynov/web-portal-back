package com.centernit.webportal.dto.content;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class NewsPageDTO {
    private final List<NewsDTO> items;
    private final long total;
    private final int page;
    private final int pageSize;
}
