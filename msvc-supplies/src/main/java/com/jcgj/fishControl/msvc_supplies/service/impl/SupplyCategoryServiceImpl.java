package com.jcgj.fishControl.msvc_supplies.service.impl;

import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyCategoryRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyCategoryResponseDto;
import com.jcgj.fishControl.msvc_supplies.entity.SupplyCategory;
import com.jcgj.fishControl.msvc_supplies.exception.CategoryHasSuppliesException;
import com.jcgj.fishControl.msvc_supplies.exception.DuplicateCategoryNameException;
import com.jcgj.fishControl.msvc_supplies.exception.SupplyCategoryNotFoundException;
import com.jcgj.fishControl.msvc_supplies.mapper.SupplyCategoryMapper;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyCategoryRepository;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyRepository;
import com.jcgj.fishControl.msvc_supplies.service.SupplyCategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class SupplyCategoryServiceImpl implements SupplyCategoryService {

    private final SupplyCategoryRepository supplyCategoryRepository;
    private final SupplyRepository supplyRepository;
    private final SupplyCategoryMapper supplyCategoryMapper;

    @Override
    public SupplyCategoryResponseDto create(SupplyCategoryRequestDto dto) {
        log.debug("Creando categoría con nombre: {}", dto.getName());

        if (supplyCategoryRepository.existsByName(dto.getName())) {
            throw new DuplicateCategoryNameException(dto.getName());
        }

        SupplyCategory category = SupplyCategory.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .build();

        SupplyCategory saved = supplyCategoryRepository.save(category);
        log.info("Categoría creada con id: {}", saved.getId());
        return supplyCategoryMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplyCategoryResponseDto> findAll() {
        log.debug("Listando todas las categorías");
        return supplyCategoryRepository.findAll()
                .stream()
                .map(supplyCategoryMapper::toResponse)
                .toList();
    }

    @Override
    public SupplyCategoryResponseDto update(Long id, SupplyCategoryRequestDto dto) {
        log.debug("Actualizando categoría id: {}", id);

        SupplyCategory category = supplyCategoryRepository.findById(id)
                .orElseThrow(() -> new SupplyCategoryNotFoundException(id));

        if (supplyCategoryRepository.existsByNameAndIdNot(dto.getName(), id)) {
            throw new DuplicateCategoryNameException(dto.getName());
        }

        category.setName(dto.getName());
        category.setDescription(dto.getDescription());

        SupplyCategory updated = supplyCategoryRepository.save(category);
        log.info("Categoría actualizada id: {}", id);
        return supplyCategoryMapper.toResponse(updated);
    }

    @Override
    public void delete(Long id) {
        log.debug("Eliminando categoría id: {}", id);

        if (!supplyCategoryRepository.existsById(id)) {
            throw new SupplyCategoryNotFoundException(id);
        }

        if (supplyRepository.existsByCategoryId(id)) {
            throw new CategoryHasSuppliesException(id);
        }

        supplyCategoryRepository.deleteById(id);
        log.info("Categoría eliminada id: {}", id);
    }
}
