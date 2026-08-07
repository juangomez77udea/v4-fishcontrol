package com.jcgj.fishControl.msvc_supplies.service;

import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyCategoryRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyCategoryResponseDto;

import java.util.List;

public interface SupplyCategoryService {

    SupplyCategoryResponseDto create(SupplyCategoryRequestDto dto);

    List<SupplyCategoryResponseDto> findAll();

    SupplyCategoryResponseDto update(Long id, SupplyCategoryRequestDto dto);

    void delete(Long id);
}
