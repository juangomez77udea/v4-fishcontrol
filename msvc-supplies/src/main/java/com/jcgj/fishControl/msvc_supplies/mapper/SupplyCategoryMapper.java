package com.jcgj.fishControl.msvc_supplies.mapper;

import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyCategoryResponseDto;
import com.jcgj.fishControl.msvc_supplies.entity.SupplyCategory;
import org.springframework.stereotype.Component;

@Component
public class SupplyCategoryMapper {

    public SupplyCategoryResponseDto toResponse(SupplyCategory category) {
        return SupplyCategoryResponseDto.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}
