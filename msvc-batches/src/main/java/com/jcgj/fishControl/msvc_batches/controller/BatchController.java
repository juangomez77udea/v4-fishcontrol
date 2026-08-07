package com.jcgj.fishControl.msvc_batches.controller;

import com.jcgj.fishControl.msvc_batches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.dto.MortalityUpdateDto;
import com.jcgj.fishControl.msvc_batches.service.BatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService batchService;

    @PostMapping
    public ResponseEntity<BatchResponseDto> create(@Valid @RequestBody BatchRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(batchService.createBatch(dto));
    }

    @GetMapping
    public ResponseEntity<List<BatchResponseDto>> getAll() {
        return ResponseEntity.ok(batchService.getAllBatches());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BatchResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(batchService.getBatchById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BatchResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody BatchRequestDto dto) {
        return ResponseEntity.ok(batchService.updateBatch(id, dto));
    }

    @PatchMapping("/{id}/slaughter")
    public ResponseEntity<BatchResponseDto> registerSlaughter(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate slaughterDate) {
        return ResponseEntity.ok(batchService.registerSlaughter(id, slaughterDate));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        batchService.deleteBatch(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/mortality")
    public ResponseEntity<BatchResponseDto> applyMortality(
            @PathVariable Long id,
            @Valid @RequestBody MortalityUpdateDto dto) {
        return ResponseEntity.ok(batchService.applyMortality(id, dto.getDeadCount()));
    }
}
