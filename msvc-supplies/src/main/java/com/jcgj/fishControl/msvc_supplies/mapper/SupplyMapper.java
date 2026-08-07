package com.jcgj.fishControl.msvc_supplies.mapper;

import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyResponseDto;
import com.jcgj.fishControl.msvc_supplies.entity.Supply;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SupplyMapper {

    private final SupplyCategoryMapper supplyCategoryMapper;

    public SupplyResponseDto toResponse(Supply supply) {
        return SupplyResponseDto.builder()
                .id(supply.getId())
                .name(supply.getName())
                .category(supplyCategoryMapper.toResponse(supply.getCategory()))
                .unit(supply.getUnit())
                .stock(supply.getStock())
                .minStock(supply.getMinStock())
                .description(supply.getDescription())
                .brand(supply.getBrand())
                .price(supply.getPrice())
                .createdAt(supply.getCreatedAt())
                .updatedAt(supply.getUpdatedAt())
                .build();
    }
}
