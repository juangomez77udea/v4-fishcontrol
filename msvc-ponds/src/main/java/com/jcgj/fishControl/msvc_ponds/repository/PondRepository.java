package com.jcgj.fishControl.msvc_ponds.repository;

import com.jcgj.fishControl.msvc_ponds.entity.Pond;
import com.jcgj.fishControl.msvc_ponds.entity.PondStatus;
import com.jcgj.fishControl.msvc_ponds.entity.PondType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PondRepository extends JpaRepository<Pond, Long> {

    List<Pond> findByBatchId(Long batchId);

    List<Pond> findByStatus(PondStatus status);

    List<Pond> findByPondType(PondType pondType);

    List<Pond> findByPondTypeAndStatus(PondType pondType, PondStatus status);

    boolean existsByIdAndBatchId(Long id, Long batchId);

    boolean existsByIdAndStatus(Long id, PondStatus status);
}
