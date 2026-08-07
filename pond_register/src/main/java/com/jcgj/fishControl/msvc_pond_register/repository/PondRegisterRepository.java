package com.jcgj.fishControl.msvc_pond_register.repository;

import com.jcgj.fishControl.msvc_pond_register.entity.PondRegister;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PondRegisterRepository extends JpaRepository<PondRegister, Long> {

    List<PondRegister> findByPondIdOrderByDateAsc(Long pondId);

    List<PondRegister> findByPondIdAndDateBetweenOrderByDateAsc(Long pondId, LocalDate from, LocalDate to);

    boolean existsByPondIdAndDate(Long pondId, LocalDate date);
}
