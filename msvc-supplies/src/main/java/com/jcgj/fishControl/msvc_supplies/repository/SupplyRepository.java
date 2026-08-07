package com.jcgj.fishControl.msvc_supplies.repository;

import com.jcgj.fishControl.msvc_supplies.entity.Supply;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SupplyRepository extends JpaRepository<Supply, Long> {

    Page<Supply> findByCategoryId(Long categoryId, Pageable pageable);

    Page<Supply> findByNameContainingIgnoreCase(String name, Pageable pageable);

    Page<Supply> findByCategoryIdAndNameContainingIgnoreCase(Long categoryId, String name, Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    @Query("SELECT s FROM Supply s WHERE s.stock <= s.minStock")
    Page<Supply> findLowStock(Pageable pageable);
}
