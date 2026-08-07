package com.jcgj.fishControl.msvc_pond_register.controller;

import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterRequestDto;
import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterResponseDto;
import com.jcgj.fishControl.msvc_pond_register.dto.WeightUpdateDto;
import com.jcgj.fishControl.msvc_pond_register.service.PondRegisterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pond-registers")
@RequiredArgsConstructor
public class PondRegisterController {

    private final PondRegisterService pondRegisterService;

    @PostMapping
    public ResponseEntity<PondRegisterResponseDto> createDailyRegister(
            @Valid @RequestBody PondRegisterRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pondRegisterService.createDailyRegister(dto));
    }

    @PatchMapping("/{id}/weight")
    public ResponseEntity<PondRegisterResponseDto> updateWeight(
            @PathVariable Long id,
            @Valid @RequestBody WeightUpdateDto dto) {
        return ResponseEntity.ok(pondRegisterService.updateWeight(id, dto));
    }

    @GetMapping
    public ResponseEntity<List<PondRegisterResponseDto>> getRegistersByPond(
            @RequestParam Long pondId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(pondRegisterService.getRegistersByPond(pondId, from, to));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PondRegisterResponseDto> getRegisterById(@PathVariable Long id) {
        return ResponseEntity.ok(pondRegisterService.getRegisterById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRegister(@PathVariable Long id) {
        pondRegisterService.deleteRegister(id);
        return ResponseEntity.noContent().build();
    }
}
