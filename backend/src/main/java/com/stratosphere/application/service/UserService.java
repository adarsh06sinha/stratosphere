package com.stratosphere.application.service;

import com.stratosphere.application.dto.CreateUserRequest;
import com.stratosphere.application.dto.UpdateUserRequest;
import com.stratosphere.application.dto.UserResponse;
import com.stratosphere.application.mapper.UserMapper;
import com.stratosphere.config.CacheConfig;
import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.exception.DuplicateResourceException;
import com.stratosphere.domain.exception.ResourceNotFoundException;
import com.stratosphere.domain.user.Role;
import com.stratosphere.domain.user.UserId;
import com.stratosphere.infrastructure.persistence.entity.UserEntity;
import com.stratosphere.infrastructure.persistence.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String RES_USER = "User";

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional
    public UserResponse create(CreateUserRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new DuplicateResourceException(RES_USER, "email", req.email());
        }

        UserEntity entity = UserEntity.builder()
                .id(UserId.newId().value())
                .firstName(req.firstName())
                .lastName(req.lastName())
                .email(req.email().toLowerCase())
                .phoneNumber(req.phoneNumber())
                .passwordHash(passwordEncoder.encode(req.password()))
                .role(req.role())
                .status(Status.ACTIVE)
                .organizationId(req.organizationId())
                .build();

        UserEntity saved = userRepository.save(entity);
        auditService.record("USER_CREATED", RES_USER, saved.getId(), "email=" + saved.getEmail());
        return userMapper.toResponse(saved);
    }

    @Cacheable(value = CacheConfig.CACHE_USER_BY_ID, key = "#id")
    @Transactional(readOnly = true)
    public UserResponse get(String id) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_USER, id));
        return userMapper.toResponse(entity);
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_USER_BY_ID, key = "#id"),
            @CacheEvict(value = CacheConfig.CACHE_USER_BY_EMAIL, allEntries = true)
    })
    @Transactional
    public UserResponse update(String id, UpdateUserRequest req) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_USER, id));

        if (req.firstName() != null) entity.setFirstName(req.firstName());
        if (req.lastName() != null) entity.setLastName(req.lastName());
        if (req.phoneNumber() != null) entity.setPhoneNumber(req.phoneNumber());
        if (req.role() != null) entity.setRole(req.role());
        if (req.organizationId() != null) entity.setOrganizationId(req.organizationId());

        UserEntity saved = userRepository.save(entity);
        auditService.record("USER_UPDATED", RES_USER, id, null);
        return userMapper.toResponse(saved);
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_USER_BY_ID, key = "#id"),
            @CacheEvict(value = CacheConfig.CACHE_USER_BY_EMAIL, allEntries = true)
    })
    @Transactional
    public void delete(String id) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_USER, id));
        // Soft delete — preserves audit/foreign keys.
        entity.setStatus(Status.DELETED);
        userRepository.save(entity);
        auditService.record("USER_DELETED", RES_USER, id, null);
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_USER_BY_ID, key = "#id"),
            @CacheEvict(value = CacheConfig.CACHE_USER_BY_EMAIL, allEntries = true)
    })
    @Transactional
    public UserResponse setStatus(String id, Status status) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RES_USER, id));
        entity.setStatus(status);
        UserEntity saved = userRepository.save(entity);
        auditService.record("USER_STATUS_CHANGED", RES_USER, id, "status=" + status);
        return userMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> search(String q, Status status, Role role, Pageable pageable) {
        return userRepository.search(q, status, role, pageable).map(userMapper::toResponse);
    }
}
