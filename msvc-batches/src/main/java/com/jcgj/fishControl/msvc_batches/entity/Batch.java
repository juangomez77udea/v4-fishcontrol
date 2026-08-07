package com.jcgj.fishControl.msvc_batches.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "batches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "fish_species", nullable = false)
    private FishSpecies fishSpecies;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(name = "entry_age_days", nullable = false)
    private Integer entryAgeDays;

    @Column(name = "initial_animal_count", nullable = false)
    private Integer initialAnimalCount;

    @Column(name = "current_animal_count", nullable = false)
    private Integer currentAnimalCount;

    @Column(name = "slaughter_date")
    private LocalDate slaughterDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BatchStatus status;

    @PrePersist
    private void prePersist() {
        if (this.status == null) {
            this.status = BatchStatus.ACTIVE;
        }
        if (this.currentAnimalCount == null) {
            this.currentAnimalCount = this.initialAnimalCount;
        }
    }
}
