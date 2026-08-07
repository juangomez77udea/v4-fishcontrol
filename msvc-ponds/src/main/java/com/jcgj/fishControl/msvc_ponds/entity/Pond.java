package com.jcgj.fishControl.msvc_ponds.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "ponds")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pond {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "pond_type", nullable = false)
    private PondType pondType;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "animal_count", nullable = false)
    private Integer animalCount;

    @Column(name = "entry_date")
    private LocalDate entryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PondStatus status;

    @Column(name = "transfer_date")
    private LocalDate transferDate;

    @Column(name = "transfer_target_pond_id")
    private Long transferTargetPondId;

    @PrePersist
    private void prePersist() {
        if (this.status == null) this.status = PondStatus.AVAILABLE;
        if (this.animalCount == null) this.animalCount = 0;
    }
}
