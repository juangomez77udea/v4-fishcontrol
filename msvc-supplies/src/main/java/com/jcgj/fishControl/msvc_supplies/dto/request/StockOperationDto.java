package com.jcgj.fishControl.msvc_supplies.dto.request;

import com.jcgj.fishControl.msvc_supplies.enums.StockOperation;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class StockOperationDto {

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.001", message = "La cantidad debe ser mayor que cero")
    private BigDecimal quantity;

    @NotNull(message = "La operación es obligatoria")
    private StockOperation operation;
}
