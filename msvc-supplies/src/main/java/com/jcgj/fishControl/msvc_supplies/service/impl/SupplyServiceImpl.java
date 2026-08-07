package com.jcgj.fishControl.msvc_supplies.service.impl;

import com.jcgj.fishControl.msvc_supplies.dto.request.StockOperationDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyUpdateDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyResponseDto;
import com.jcgj.fishControl.msvc_supplies.entity.Supply;
import com.jcgj.fishControl.msvc_supplies.entity.SupplyCategory;
import com.jcgj.fishControl.msvc_supplies.enums.StockOperation;
import com.jcgj.fishControl.msvc_supplies.exception.InsufficientStockException;
import com.jcgj.fishControl.msvc_supplies.exception.SupplyCategoryNotFoundException;
import com.jcgj.fishControl.msvc_supplies.exception.SupplyNotFoundException;
import com.jcgj.fishControl.msvc_supplies.mapper.SupplyMapper;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyCategoryRepository;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyRepository;
import com.jcgj.fishControl.msvc_supplies.service.SupplyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class SupplyServiceImpl implements SupplyService {

    private final SupplyRepository supplyRepository;
    private final SupplyCategoryRepository supplyCategoryRepository;
    private final SupplyMapper supplyMapper;

    @Override
    public SupplyResponseDto create(SupplyRequestDto dto) {
        log.debug("Creando insumo con nombre: {}", dto.getName());

        SupplyCategory category = supplyCategoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new SupplyCategoryNotFoundException(dto.getCategoryId()));

        Supply supply = Supply.builder()
                .name(dto.getName())
                .category(category)
                .unit(dto.getUnit())
                .stock(dto.getStock())
                .minStock(dto.getMinStock())
                .description(dto.getDescription())
                .brand(dto.getBrand())
                .price(dto.getPrice())
                .build();

        Supply saved = supplyRepository.save(supply);
        log.info("Insumo creado con id: {}", saved.getId());
        return supplyMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SupplyResponseDto> findAll(Pageable pageable, Long categoryId, String name) {
        log.debug("Listando insumos — categoryId={}, name={}", categoryId, name);

        Page<Supply> page;
        if (categoryId != null && name != null && !name.isBlank()) {
            page = supplyRepository.findByCategoryIdAndNameContainingIgnoreCase(categoryId, name, pageable);
        } else if (categoryId != null) {
            page = supplyRepository.findByCategoryId(categoryId, pageable);
        } else if (name != null && !name.isBlank()) {
            page = supplyRepository.findByNameContainingIgnoreCase(name, pageable);
        } else {
            page = supplyRepository.findAll(pageable);
        }

        return page.map(supplyMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplyResponseDto findById(Long id) {
        log.debug("Buscando insumo id: {}", id);
        Supply supply = supplyRepository.findById(id)
                .orElseThrow(() -> new SupplyNotFoundException(id));
        return supplyMapper.toResponse(supply);
    }

    @Override
    public SupplyResponseDto update(Long id, SupplyUpdateDto dto) {
        log.debug("Actualizando insumo id: {}", id);

        Supply supply = supplyRepository.findById(id)
                .orElseThrow(() -> new SupplyNotFoundException(id));

        SupplyCategory category = supplyCategoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new SupplyCategoryNotFoundException(dto.getCategoryId()));

        supply.setName(dto.getName());
        supply.setCategory(category);
        supply.setUnit(dto.getUnit());
        supply.setStock(dto.getStock());
        supply.setMinStock(dto.getMinStock());
        supply.setDescription(dto.getDescription());
        supply.setBrand(dto.getBrand());
        supply.setPrice(dto.getPrice());

        Supply updated = supplyRepository.save(supply);
        log.info("Insumo actualizado id: {}", id);
        return supplyMapper.toResponse(updated);
    }

    @Override
    public void delete(Long id) {
        log.debug("Eliminando insumo id: {}", id);

        if (!supplyRepository.existsById(id)) {
            throw new SupplyNotFoundException(id);
        }

        supplyRepository.deleteById(id);
        log.info("Insumo eliminado id: {}", id);
    }

    @Override
    public SupplyResponseDto updateStock(Long id, StockOperationDto dto) {
        log.debug("Actualizando stock insumo id: {} — operación={}, cantidad={}", id, dto.getOperation(), dto.getQuantity());

        Supply supply = supplyRepository.findById(id)
                .orElseThrow(() -> new SupplyNotFoundException(id));

        BigDecimal newStock;
        if (dto.getOperation() == StockOperation.ADD) {
            newStock = supply.getStock().add(dto.getQuantity());
        } else {
            newStock = supply.getStock().subtract(dto.getQuantity());
            if (newStock.compareTo(BigDecimal.ZERO) < 0) {
                throw new InsufficientStockException();
            }
        }

        supply.setStock(newStock);
        Supply updated = supplyRepository.save(supply);
        log.info("Stock actualizado insumo id: {} — nuevo stock={}", id, newStock);
        return supplyMapper.toResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SupplyResponseDto> findLowStock(Pageable pageable) {
        log.debug("Listando insumos con bajo stock");
        return supplyRepository.findLowStock(pageable).map(supplyMapper::toResponse);
    }
}
