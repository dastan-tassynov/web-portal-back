package com.centernit.webportal.common;

import com.centernit.webportal.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNumbersTest {

    @Test
    void acceptsUsualKazakhFormats() {
        assertThat(PhoneNumbers.normalize("+77071234567")).isEqualTo("+77071234567");
        assertThat(PhoneNumbers.normalize("8 707 123 45 67")).isEqualTo("+77071234567");
        assertThat(PhoneNumbers.normalize("+7 (707) 123-45-67")).isEqualTo("+77071234567");
        assertThat(PhoneNumbers.normalize("7071234567")).isEqualTo("+77071234567");
        assertThat(PhoneNumbers.normalize("  ")).isNull();
        assertThat(PhoneNumbers.normalize(null)).isNull();
    }

    @Test
    void rejectsIncompleteOrForeignNumbers() {
        for (String bad : new String[]{"8700", "970 210", "+79161234567", "707123456", "+7 707 123 45 678", "abc"}) {
            assertThatThrownBy(() -> PhoneNumbers.normalize(bad)).as(bad).isInstanceOf(BadRequestException.class);
        }
    }
}
