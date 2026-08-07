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
public class TransferRequestDto {

    @NotNull(message = "El ID del estanque destino es obligatorio")
    private Long targetPondId;

    @NotNull(message = "La fecha de traslado es obligatoria")
    @PastOrPresent(message = "La fecha de traslado no puede ser futura")
    private LocalDate transferDate;

    @NotNull(message = "La cantidad de animales a trasladar es obligatoria")
    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    private Integer animalCount;
}
