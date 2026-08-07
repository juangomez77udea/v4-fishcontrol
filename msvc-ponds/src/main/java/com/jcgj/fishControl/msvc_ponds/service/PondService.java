package com.jcgj.fishControl.msvc_ponds.service;

import com.jcgj.fishControl.msvc_ponds.dto.*;

import java.util.List;

public interface PondService {

    PondResponseDto createPond(PondRequestDto dto);

    List<PondResponseDto> getAllPonds();

    PondResponseDto getPondById(Long id);

    List<PondResponseDto> getPondsByBatch(Long batchId);

    PondResponseDto assignBatchToPond(Long pondId, AssignBatchDto dto);

    PondResponseDto transferAnimals(Long pondId, TransferRequestDto dto);

    PondResponseDto reportMortality(Long pondId, MortalityReportDto dto);

    void deletePond(Long id);
}
