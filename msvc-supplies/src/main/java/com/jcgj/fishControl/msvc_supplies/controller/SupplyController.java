package com.jcgj.fishControl.msvc_supplies.controller;

import com.jcgj.fishControl.msvc_supplies.dto.request.StockOperationDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyUpdateDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyResponseDto;
import com.jcgj.fishControl.msvc_supplies.service.SupplyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/supplies")
@RequiredArgsConstructor
public class SupplyController {

    private final SupplyService supplyService;

    @PostMapping
    public ResponseEntity<SupplyResponseDto> create(
            @Valid @RequestBody SupplyRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplyService.create(dto));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<Page<SupplyResponseDto>> findLowStock(
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(supplyService.findLowStock(pageable));
    }

    @GetMapping
    public ResponseEntity<Page<SupplyResponseDto>> findAll(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String name,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(supplyService.findAll(pageable, categoryId, name));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SupplyResponseDto> findById(@PathVariable Long id) {
        return ResponseEntity.ok(supplyService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SupplyResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody SupplyUpdateDto dto) {
        return ResponseEntity.ok(supplyService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        supplyService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<SupplyResponseDto> updateStock(
            @PathVariable Long id,
            @Valid @RequestBody StockOperationDto dto) {
        return ResponseEntity.ok(supplyService.updateStock(id, dto));
    }
}
