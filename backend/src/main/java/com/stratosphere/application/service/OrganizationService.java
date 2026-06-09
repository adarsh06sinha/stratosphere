package com.stratosphere.application.service;

import com.stratosphere.application.dto.CreateOrganizationRequest;
import com.stratosphere.application.dto.OrganizationResponse;
import com.stratosphere.application.dto.UpdateOrganizationRequest;
import com.stratosphere.application.mapper.OrganizationMapper;
import com.stratosphere.config.CacheConfig;
import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.exception.DuplicateResourceException;
import com.stratosphere.domain.exception.ResourceNotFoundException;
import com.stratosphere.domain.organization.OrganizationId;
import com.stratosphere.infrastructure.persistence.entity.OrganizationEntity;
import com.stratosphere.infrastructure.persistence.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private static final String RES_ORG = "Organization";

    private final OrganizationRepository organizationRepository;
    private final OrganizationMapper organizationMapper;
    private final AuditService auditService;

    @Transactional
    public OrganizationResponse create(CreateOrganizationRequest req) {
        if (organizationRepository.existsByOrganizationNameIgnoreCase(req.organizationName())) {
            throw new DuplicateResourceException(RES_ORG, "organizationName", req.organizationName());
        }

        OrganizationEntity entity = OrganizationEntity.builder()
                .id(OrganizationId.newId().value())
                .organizationName(req.organizationName())
                .description(req.description())
                .status(Status.ACTIVE)
                .build();

        OrganizationEntity saved = organizationRepository.save(entity);
        auditService.record("ORG_CREATED", RES_ORG, saved.getId(), "name=" + saved.getOrganizationName());
        return organizationMapper.toResponse(saved);
    }

    @Cacheable(value = CacheConfig.CACHE_ORG_BY_ID, key = "#id")
    @Transactional(readOnly = true)
    public OrganizationResponse get(String id) {
        OrganizationEntity entity = organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_ORG, id));
        return organizationMapper.toResponse(entity);
    }

    @CacheEvict(value = CacheConfig.CACHE_ORG_BY_ID, key = "#id")
    @Transactional
    public OrganizationResponse update(String id, UpdateOrganizationRequest req) {
        OrganizationEntity entity = organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_ORG, id));
        if (req.organizationName() != null) entity.setOrganizationName(req.organizationName());
        if (req.description() != null) entity.setDescription(req.description());
        OrganizationEntity saved = organizationRepository.save(entity);
        auditService.record("ORG_UPDATED", RES_ORG, id, null);
        return organizationMapper.toResponse(saved);
    }

    @CacheEvict(value = CacheConfig.CACHE_ORG_BY_ID, key = "#id")
    @Transactional
    public void delete(String id) {
        OrganizationEntity entity = organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_ORG, id));
        entity.setStatus(Status.DELETED);
        organizationRepository.save(entity);
        auditService.record("ORG_DELETED", RES_ORG, id, null);
    }

    @Transactional(readOnly = true)
    public Page<OrganizationResponse> list(String q, Status status, Pageable pageable) {
        return organizationRepository.search(q, status, pageable).map(organizationMapper::toResponse);
    }
}
