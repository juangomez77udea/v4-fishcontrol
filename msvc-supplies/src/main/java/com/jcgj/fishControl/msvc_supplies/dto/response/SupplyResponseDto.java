package com.jcgj.fishControl.msvc_supplies.dto.response;

import com.jcgj.fishControl.msvc_supplies.enums.UnitType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplyResponseDto {

    private Long id;
    private String name;
    private SupplyCategoryResponseDto category;
    private UnitType unit;
    private BigDecimal stock;
    private BigDecimal minStock;
    private String description;
    private String brand;
    private BigDecimal price;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
