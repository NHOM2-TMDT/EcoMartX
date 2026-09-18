package com.ecomart.entity.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContactStatusTest {

    @ParameterizedTest
    @ValueSource(strings = {"NEW", "new", "New", "  NEW  ", "PENDING", "pending", "Pending", "  PENDING  "})
    @DisplayName("fromString nên chuyển đổi cả 'NEW' và 'PENDING' thành ContactStatus.NEW")
    void fromString_MapsNewAndPendingToNew(String value) {
        ContactStatus status = ContactStatus.fromString(value);
        assertThat(status).isEqualTo(ContactStatus.NEW);
    }

    @ParameterizedTest
    @ValueSource(strings = {"RESOLVED", "resolved", "Resolved", "  RESOLVED  "})
    @DisplayName("fromString nên chuyển đổi 'RESOLVED' thành ContactStatus.RESOLVED")
    void fromString_MapsResolved(String value) {
        ContactStatus status = ContactStatus.fromString(value);
        assertThat(status).isEqualTo(ContactStatus.RESOLVED);
    }

    @Test
    @DisplayName("fromString nên trả về null khi đầu vào là null hoặc rỗng")
    void fromString_ReturnsNullOnEmptyOrNull() {
        assertThat(ContactStatus.fromString(null)).isNull();
        assertThat(ContactStatus.fromString("")).isNull();
        assertThat(ContactStatus.fromString("   ")).isNull();
    }

    @Test
    @DisplayName("fromString nên ném IllegalArgumentException khi đầu vào không hợp lệ")
    void fromString_ThrowsExceptionOnInvalid() {
        assertThatThrownBy(() -> ContactStatus.fromString("INVALID_STATUS"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown ContactStatus: INVALID_STATUS");
    }
}
