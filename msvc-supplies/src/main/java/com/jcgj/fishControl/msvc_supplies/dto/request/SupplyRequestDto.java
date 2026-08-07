package com.jcgj.fishControl.msvc_supplies.dto.request;

import com.jcgj.fishControl.msvc_supplies.enums.UnitType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SupplyRequestDto {

    @NotBlank(message = "El nombre del insumo es obligatorio")
    private String name;

    @NotNull(message = "La categoría es obligatoria")
    private Long categoryId;

    @NotNull(message = "La unidad de medida es obligatoria")
    private UnitType unit;

    @NotNull(message = "El stock es obligatorio")
    @DecimalMin(value = "0.0", message = "El stock no puede ser negativo")
    private BigDecimal stock;

    @NotNull(message = "El stock mínimo es obligatorio")
    @DecimalMin(value = "0.0", message = "El stock mínimo no puede ser negativo")
    private BigDecimal minStock;

    private String description;

    private String brand;

    @DecimalMin(value = "0.0", message = "El precio no puede ser negativo")
    private BigDecimal price;
}
