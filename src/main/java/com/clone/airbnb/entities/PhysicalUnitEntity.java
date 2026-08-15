package com.clone.airbnb.entities;

import com.clone.airbnb.enums.PhysicalUnitStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

@Entity(name = "physical_units")
public class PhysicalUnitEntity {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "physical_unit_id", nullable = false, updatable = false)
    private UUID physicalUnitId;

    @Getter
    @Setter
    @Column(name = "physical_unit_name", nullable = false, length = 100)
    private String physicalUnitName;

    @Getter
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomTypeEntity roomType;

    @Getter
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PhysicalUnitStatus status = PhysicalUnitStatus.AVAILABLE;

    public PhysicalUnitEntity() {}

    public PhysicalUnitEntity(String physicalUnitName, RoomTypeEntity roomType, PhysicalUnitStatus status) {
        this.physicalUnitName = physicalUnitName;
        this.roomType = roomType;
        this.status = status;
    }
}