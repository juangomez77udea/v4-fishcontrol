package com.jcgj.fishControl.msvc_pond_register.service;

import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterRequestDto;
import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterResponseDto;
import com.jcgj.fishControl.msvc_pond_register.dto.WeightUpdateDto;

import java.time.LocalDate;
import java.util.List;

public interface PondRegisterService {

    PondRegisterResponseDto createDailyRegister(PondRegisterRequestDto dto);

    PondRegisterResponseDto updateWeight(Long id, WeightUpdateDto dto);

    List<PondRegisterResponseDto> getRegistersByPond(Long pondId, LocalDate from, LocalDate to);

    PondRegisterResponseDto getRegisterById(Long id);

    void deleteRegister(Long id);
}
