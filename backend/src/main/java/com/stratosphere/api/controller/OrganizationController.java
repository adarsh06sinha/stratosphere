package com.stratosphere.api.controller;

import com.stratosphere.api.wrapper.ApiResponse;
import com.stratosphere.api.wrapper.PageResponse;
import com.stratosphere.application.dto.CreateOrganizationRequest;
import com.stratosphere.application.dto.OrganizationResponse;
import com.stratosphere.application.dto.UpdateOrganizationRequest;
import com.stratosphere.application.service.OrganizationService;
import com.stratosphere.domain.common.Status;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Organizations", description = "Org CRUD")
@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;

    @Operation(summary = "Create an organization")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<OrganizationResponse>> create(@Valid @RequestBody CreateOrganizationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(organizationService.create(req), "Organization created"));
    }

    @Operation(summary = "Get an organization by id")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrganizationResponse>> get(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.get(id)));
    }

    @Operation(summary = "List organizations")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrganizationResponse>>> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Status status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(organizationService.list(q, status, pageable))));
    }

    @Operation(summary = "Update an organization")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<OrganizationResponse>> update(@PathVariable String id,
                                                                    @Valid @RequestBody UpdateOrganizationRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.update(id, req), "Organization updated"));
    }

    @Operation(summary = "Soft-delete an organization")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        organizationService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Organization deleted"));
    }
}
