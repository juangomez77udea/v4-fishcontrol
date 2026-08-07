package com.jcgj.fishControl.msvc_ponds.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignBatchDto {

    @NotNull(message = "El ID del lote es obligatorio")
    private Long batchId;

    @NotNull(message = "La cantidad de animales es obligatoria")
    @Min(value = 1, message = "La cantidad de animales debe ser al menos 1")
    private Integer animalCount;

    @NotNull(message = "La fecha de ingreso es obligatoria")
    @PastOrPresent(message = "La fecha de ingreso no puede ser futura")
    private LocalDate entryDate;
}
