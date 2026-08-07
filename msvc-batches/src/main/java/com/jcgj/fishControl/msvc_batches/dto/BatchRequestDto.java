package com.jcgj.fishControl.msvc_batches.dto;

import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchRequestDto {

    @NotNull(message = "La especie del pez es obligatoria")
    private FishSpecies fishSpecies;

    @NotNull(message = "La fecha de ingreso es obligatoria")
    @PastOrPresent(message = "La fecha de ingreso no puede ser futura")
    private LocalDate entryDate;

    @NotNull(message = "La edad de ingreso es obligatoria")
    @Min(value = 1, message = "La edad de ingreso debe ser al menos 1 día")
    private Integer entryAgeDays;

    @NotNull(message = "La cantidad inicial de animales es obligatoria")
    @Min(value = 1, message = "La cantidad inicial debe ser mayor a cero")
    private Integer initialAnimalCount;
}
