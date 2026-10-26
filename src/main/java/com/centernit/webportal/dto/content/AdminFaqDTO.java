package com.centernit.webportal.dto.content;

import com.centernit.webportal.model.FaqItem;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AdminFaqDTO {
    private Long id;

    @NotBlank(message = "Укажите вопрос на русском")
    @Size(max = 500)
    private String questionRu;

    @Size(max = 500)
    private String questionKz;

    @NotBlank(message = "Укажите ответ на русском")
    @Size(max = 10000)
    private String answerRu;

    @Size(max = 10000)
    private String answerKz;

    private int sortOrder;

    public static AdminFaqDTO from(FaqItem f) {
        AdminFaqDTO dto = new AdminFaqDTO();
        dto.setId(f.getId());
        dto.setQuestionRu(f.getQuestionRu());
        dto.setQuestionKz(f.getQuestionKz());
        dto.setAnswerRu(f.getAnswerRu());
        dto.setAnswerKz(f.getAnswerKz());
        dto.setSortOrder(f.getSortOrder());
        return dto;
    }
}
