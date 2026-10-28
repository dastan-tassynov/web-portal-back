package com.centernit.webportal.dto.course;

import com.centernit.webportal.common.PhoneNumbers;
import com.centernit.webportal.model.ContactRequest;
import lombok.Data;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

/** Форма обратной связи. Нужен телефон или e-mail. */
@Data
public class ContactRequestDTO {
    private Long id;

    @NotBlank(message = "Укажите имя")
    @Size(max = 200)
    private String name;

    @Size(max = 30, message = PhoneNumbers.FORMAT_MESSAGE)
    private String phone;

    @Email(message = "Некорректный e-mail")
    @Size(max = 150)
    private String email;

    @Size(max = 2000, message = "Сообщение слишком длинное")
    private String message;

    /** Скрытое поле-ловушка для ботов: люди его не видят и не заполняют. */
    private String website;

    private LocalDateTime createdAt;
    private boolean processed;

    @AssertTrue(message = "Укажите телефон или e-mail")
    public boolean isContactProvided() {
        return (phone != null && !phone.isBlank()) || (email != null && !email.isBlank());
    }

    public static ContactRequestDTO from(ContactRequest r) {
        ContactRequestDTO dto = new ContactRequestDTO();
        dto.setId(r.getId());
        dto.setName(r.getName());
        dto.setPhone(r.getPhone());
        dto.setEmail(r.getEmail());
        dto.setMessage(r.getMessage());
        dto.setCreatedAt(r.getCreatedAt());
        dto.setProcessed(r.isProcessed());
        return dto;
    }
}
