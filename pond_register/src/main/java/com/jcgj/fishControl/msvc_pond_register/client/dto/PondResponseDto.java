package com.jcgj.fishControl.msvc_pond_register.client.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PondResponseDto {
    private Long id;
    private String pondType;
    private Long batchId;
    private Integer animalCount;
    private LocalDate entryDate;
    private String status;
    private LocalDate transferDate;
    private Long transferTargetPondId;
}
