package com.jcgj.fishControl.msvc_batches.repository;

import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BatchRepository extends JpaRepository<Batch, Long> {

    List<Batch> findByStatus(BatchStatus status);

    List<Batch> findByFishSpecies(FishSpecies species);

    List<Batch> findByFishSpeciesAndStatus(FishSpecies species, BatchStatus status);
}
