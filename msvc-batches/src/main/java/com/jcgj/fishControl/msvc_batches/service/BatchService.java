package com.jcgj.fishControl.msvc_batches.service;

import com.jcgj.fishControl.msvc_batches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;

import java.time.LocalDate;
import java.util.List;

public interface BatchService {

    BatchResponseDto createBatch(BatchRequestDto dto);

    List<BatchResponseDto> getAllBatches();

    BatchResponseDto getBatchById(Long id);

    BatchResponseDto updateBatch(Long id, BatchRequestDto dto);

    BatchResponseDto registerSlaughter(Long id, LocalDate slaughterDate);

    void deleteBatch(Long id);

    BatchResponseDto applyMortality(Long id, Integer deadCount);
}
