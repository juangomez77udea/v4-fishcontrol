package com.jcgj.fishControl.msvc_supplies.service;

import com.jcgj.fishControl.msvc_supplies.dto.request.StockOperationDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyUpdateDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SupplyService {

    SupplyResponseDto create(SupplyRequestDto dto);

    Page<SupplyResponseDto> findAll(Pageable pageable, Long categoryId, String name);

    SupplyResponseDto findById(Long id);

    SupplyResponseDto update(Long id, SupplyUpdateDto dto);

    void delete(Long id);

    SupplyResponseDto updateStock(Long id, StockOperationDto dto);

    Page<SupplyResponseDto> findLowStock(Pageable pageable);
}
