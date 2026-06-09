package com.stratosphere.unit;

import com.stratosphere.api.wrapper.ApiResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @Test
    void ok_response_carries_data_and_timestamp() {
        ApiResponse<String> r = ApiResponse.ok("hi");
        assertThat(r.success()).isTrue();
        assertThat(r.data()).isEqualTo("hi");
        assertThat(r.error()).isNull();
        assertThat(r.timestamp()).isNotNull();
    }

    @Test
    void error_response_has_code_and_no_data() {
        ApiResponse<Void> r = ApiResponse.error("X", "boom");
        assertThat(r.success()).isFalse();
        assertThat(r.data()).isNull();
        assertThat(r.error().code()).isEqualTo("X");
        assertThat(r.error().message()).isEqualTo("boom");
    }
}
