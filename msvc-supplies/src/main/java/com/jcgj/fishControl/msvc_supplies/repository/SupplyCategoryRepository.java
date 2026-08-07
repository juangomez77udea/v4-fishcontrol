package com.jcgj.fishControl.msvc_supplies.repository;

import com.jcgj.fishControl.msvc_supplies.entity.SupplyCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SupplyCategoryRepository extends JpaRepository<SupplyCategory, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    Optional<SupplyCategory> findByName(String name);
}
