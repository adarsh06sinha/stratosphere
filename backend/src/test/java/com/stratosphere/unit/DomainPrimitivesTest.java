package com.stratosphere.unit;

import com.stratosphere.domain.user.Role;
import com.stratosphere.domain.user.UserId;
import com.stratosphere.domain.common.Status;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainPrimitivesTest {

    @Test
    void user_id_rejects_blank() {
        assertThatThrownBy(() -> new UserId(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UserId(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void user_id_generates_random_uuid() {
        UserId a = UserId.newId();
        UserId b = UserId.newId();
        assertThat(a.value()).isNotEqualTo(b.value());
    }

    @Test
    void role_hierarchy_works() {
        assertThat(Role.SUPER_ADMIN.isAtLeast(Role.ADMIN)).isTrue();
        assertThat(Role.ADMIN.isAtLeast(Role.MANAGER)).isTrue();
        assertThat(Role.USER.isAtLeast(Role.ADMIN)).isFalse();
    }

    @Test
    void status_enum_contains_expected_values() {
        assertThat(Status.values()).contains(Status.ACTIVE, Status.INACTIVE, Status.DELETED, Status.SUSPENDED);
    }
}
