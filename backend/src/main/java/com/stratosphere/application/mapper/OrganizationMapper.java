package com.stratosphere.application.mapper;

import com.stratosphere.application.dto.OrganizationResponse;
import com.stratosphere.infrastructure.persistence.entity.OrganizationEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrganizationMapper {

    @Mapping(source = "id", target = "organizationId")
    OrganizationResponse toResponse(OrganizationEntity entity);
}
