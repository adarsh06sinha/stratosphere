package com.stratosphere.infrastructure.persistence.repository;

import com.stratosphere.domain.common.Status;
import com.stratosphere.domain.user.Role;
import com.stratosphere.infrastructure.persistence.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, String>, JpaSpecificationExecutor<UserEntity> {

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByStatus(Status status);

    @Query("""
            SELECT u FROM UserEntity u
            WHERE (:q IS NULL OR
                   LOWER(u.firstName) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(u.email)     LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:status IS NULL OR u.status = :status)
              AND (:role   IS NULL OR u.role   = :role)
            """)
    Page<UserEntity> search(@Param("q") String q,
                            @Param("status") Status status,
                            @Param("role") Role role,
                            Pageable pageable);
}
