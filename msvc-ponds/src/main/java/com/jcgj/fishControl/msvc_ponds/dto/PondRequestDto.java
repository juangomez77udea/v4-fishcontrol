package com.jcgj.fishControl.msvc_ponds.dto;

import com.jcgj.fishControl.msvc_ponds.entity.PondType;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PondRequestDto {

    @NotNull(message = "El tipo de estanque es obligatorio")
    private PondType pondType;
}
