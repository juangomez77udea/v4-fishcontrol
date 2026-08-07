package com.jcgj.fishControl.msvc_supplies.controller;

import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyCategoryRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyCategoryResponseDto;
import com.jcgj.fishControl.msvc_supplies.service.SupplyCategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/supply-categories")
@RequiredArgsConstructor
public class SupplyCategoryController {

    private final SupplyCategoryService supplyCategoryService;

    @PostMapping
    public ResponseEntity<SupplyCategoryResponseDto> create(
            @Valid @RequestBody SupplyCategoryRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplyCategoryService.create(dto));
    }

    @GetMapping
    public ResponseEntity<List<SupplyCategoryResponseDto>> findAll() {
        return ResponseEntity.ok(supplyCategoryService.findAll());
    }

    @PutMapping("/{id}")
    public ResponseEntity<SupplyCategoryResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody SupplyCategoryRequestDto dto) {
        return ResponseEntity.ok(supplyCategoryService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        supplyCategoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
