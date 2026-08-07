package com.jcgj.fishControl.msvc_ponds.controller;

import com.jcgj.fishControl.msvc_ponds.dto.*;
import com.jcgj.fishControl.msvc_ponds.service.PondService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ponds")
@RequiredArgsConstructor
public class PondController {

    private final PondService pondService;

    @PostMapping
    public ResponseEntity<PondResponseDto> createPond(@Valid @RequestBody PondRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pondService.createPond(dto));
    }

    @GetMapping
    public ResponseEntity<List<PondResponseDto>> getAllPonds() {
        return ResponseEntity.ok(pondService.getAllPonds());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PondResponseDto> getPondById(@PathVariable Long id) {
        return ResponseEntity.ok(pondService.getPondById(id));
    }

    @GetMapping("/batch/{batchId}")
    public ResponseEntity<List<PondResponseDto>> getPondsByBatch(@PathVariable Long batchId) {
        return ResponseEntity.ok(pondService.getPondsByBatch(batchId));
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<PondResponseDto> assignBatch(
            @PathVariable Long id,
            @Valid @RequestBody AssignBatchDto dto) {
        return ResponseEntity.ok(pondService.assignBatchToPond(id, dto));
    }

    @PostMapping("/{id}/transfer")
    public ResponseEntity<PondResponseDto> transferAnimals(
            @PathVariable Long id,
            @Valid @RequestBody TransferRequestDto dto) {
        return ResponseEntity.ok(pondService.transferAnimals(id, dto));
    }

    @PostMapping("/{id}/mortality")
    public ResponseEntity<PondResponseDto> reportMortality(
            @PathVariable Long id,
            @Valid @RequestBody MortalityReportDto dto) {
        return ResponseEntity.ok(pondService.reportMortality(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePond(@PathVariable Long id) {
        pondService.deletePond(id);
        return ResponseEntity.noContent().build();
    }
}
