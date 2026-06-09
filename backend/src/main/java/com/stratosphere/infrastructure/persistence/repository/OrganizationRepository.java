package com.stratosphere.infrastructure.persistence.repository;

import com.stratosphere.domain.common.Status;
import com.stratosphere.infrastructure.persistence.entity.OrganizationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganizationRepository extends JpaRepository<OrganizationEntity, String> {

    Optional<OrganizationEntity> findByOrganizationNameIgnoreCase(String name);

    boolean existsByOrganizationNameIgnoreCase(String name);

    long countByStatus(Status status);

    @Query("""
            SELECT o FROM OrganizationEntity o
            WHERE (:q IS NULL OR LOWER(o.organizationName) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:status IS NULL OR o.status = :status)
            """)
    Page<OrganizationEntity> search(@Param("q") String q,
                                    @Param("status") Status status,
                                    Pageable pageable);
}
