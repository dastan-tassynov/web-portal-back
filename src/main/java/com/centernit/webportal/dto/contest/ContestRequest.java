package com.centernit.webportal.dto.contest;

import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ContestRequest {
    @NotBlank
    @Size(max = 300)
    private String titleRu;
    @NotBlank
    @Size(max = 300)
    private String titleKz;
    @Size(max = 10000)
    private String descriptionRu;
    @Size(max = 10000)
    private String descriptionKz;
    @NotNull
    @DecimalMin("0")
    private BigDecimal price;
    @Size(max = 300)
    private String materialsEmail;
    private boolean active;
    @Valid
    @NotEmpty(message = "Добавьте хотя бы одну номинацию")
    private List<NominationRequest> nominations = new ArrayList<>();

    @Getter
    @Setter
    public static class NominationRequest {
        /** null — новая номинация. */
        private Long id;
        @NotBlank
        @Size(max = 300)
        private String titleRu;
        @NotBlank
        @Size(max = 300)
        private String titleKz;
    }
}
