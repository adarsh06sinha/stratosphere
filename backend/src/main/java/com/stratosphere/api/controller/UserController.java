package com.stratosphere.api.controller;

import com.stratosphere.api.wrapper.ApiResponse;
import com.stratosphere.api.wrapper.PageResponse;
import com.stratosphere.application.dto.CreateUserRequest;
import com.stratosphere.application.dto.UpdateUserRequest;
import com.stratosphere.application.dto.UserResponse;
import com.stratosphere.application.service.UserService;
import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.user.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Users", description = "User CRUD, search, status transitions")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Create a new user (admin only)")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody CreateUserRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(userService.create(req), "User created successfully"));
    }

    @Operation(summary = "Fetch a user by id")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> get(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.get(id)));
    }

    @Operation(summary = "Search & paginate users")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Role role,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(userService.search(q, status, role, pageable))));
    }

    @Operation(summary = "Update a user (admin only)")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> update(@PathVariable String id,
                                                            @Valid @RequestBody UpdateUserRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(userService.update(id, req), "User updated successfully"));
    }

    @Operation(summary = "Soft-delete a user (admin only)")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        userService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "User deleted"));
    }

    @Operation(summary = "Activate / deactivate a user")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> setStatus(@PathVariable String id,
                                                               @RequestParam Status status) {
        return ResponseEntity.ok(ApiResponse.ok(userService.setStatus(id, status), "Status updated"));
    }
}
