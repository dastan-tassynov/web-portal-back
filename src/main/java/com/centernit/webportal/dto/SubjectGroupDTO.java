package com.centernit.webportal.dto;

import lombok.Data;

import java.util.List;

@Data
public class SubjectGroupDTO {
    private String programCode;

    private String groupTitle;

    private List<SubjectShortDTO> courses;
}
