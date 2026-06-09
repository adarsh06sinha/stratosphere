package com.stratosphere.integration;

import com.stratosphere.StratosphereApplication;
import com.stratosphere.application.dto.CreateUserRequest;
import com.stratosphere.application.dto.UpdateUserRequest;
import com.stratosphere.application.service.UserService;
import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.exception.DuplicateResourceException;
import com.stratosphere.domain.user.Role;
import com.stratosphere.infrastructure.persistence.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = StratosphereApplication.class)
@ActiveProfiles("test")
@Testcontainers
class UserServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("stratosphere")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", () -> "localhost");
        registry.add("spring.data.redis.port", () -> "16379");  // unused; we disable cache via profile
        registry.add("spring.cache.type", () -> "none");
        registry.add("stratosphere.security.jwt.secret",
                () -> "test-secret-test-secret-test-secret-test-secret");
    }

    @Autowired UserService userService;
    @Autowired UserRepository userRepository;

    @AfterEach
    void cleanup() {
        userRepository.deleteAll();
    }

    @Test
    void create_and_fetch_user_round_trip() {
        var req = new CreateUserRequest(
                "Ada", "Lovelace", "ada@example.com", "+1 555 0001",
                "SuperSecret123!", Role.MANAGER, null);
        var created = userService.create(req);
        assertThat(created.id()).isNotBlank();
        assertThat(created.email()).isEqualTo("ada@example.com");
        assertThat(created.status()).isEqualTo(Status.ACTIVE);

        var fetched = userService.get(created.id());
        assertThat(fetched.firstName()).isEqualTo("Ada");
    }

    @Test
    void rejects_duplicate_email() {
        var req = new CreateUserRequest(
                "A", "B", "dup@example.com", null,
                "SuperSecret123!", Role.USER, null);
        userService.create(req);
        assertThatThrownBy(() -> userService.create(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void search_filters_by_query_and_status() {
        userService.create(new CreateUserRequest("Alice", "X", "a@x.io", null, "Secret123!", Role.USER, null));
        userService.create(new CreateUserRequest("Bob",   "Y", "b@x.io", null, "Secret123!", Role.USER, null));
        var page = userService.search("ali", null, null, PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).firstName()).isEqualTo("Alice");
    }

    @Test
    void update_changes_phone() {
        var created = userService.create(new CreateUserRequest(
                "U", "V", "u@v.io", null, "Secret123!", Role.USER, null));
        var updated = userService.update(created.id(),
                new UpdateUserRequest(null, null, "+91 99999 11111", null, null));
        assertThat(updated.phoneNumber()).isEqualTo("+91 99999 11111");
    }

    @Test
    void delete_soft_deletes_status() {
        var created = userService.create(new CreateUserRequest(
                "D", "Q", "d@q.io", null, "Secret123!", Role.USER, null));
        userService.delete(created.id());
        var entity = userRepository.findById(created.id()).orElseThrow();
        assertThat(entity.getStatus()).isEqualTo(Status.DELETED);
    }
}
