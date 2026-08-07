package com.jcgj.fishControl.msvc_pond_register.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "pond_registers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PondRegister {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pond_id", nullable = false)
    private Long pondId;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false)
    private ProductionStage stage;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(name = "mortality", nullable = false)
    private Integer mortality;

    @Column(name = "food_supplied_grams", nullable = false)
    private Double foodSuppliedGrams;

    @Column(name = "average_weight_grams")
    private Double averageWeightGrams;

    @Column(name = "calculated_biomass_kg")
    private Double calculatedBiomassKg;

    @Column(name = "live_animal_count")
    private Integer liveAnimalCount;
}
