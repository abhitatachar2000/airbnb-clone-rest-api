package com.clone.airbnb.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "inventory")
public class InventoryEntity {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "inventory_id", nullable = false, updatable = false)
    private UUID inventoryId;

    @Getter
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomTypeEntity roomType;

    @Getter
    @Setter
    @Column(name = "inventory_date", nullable = false)
    private LocalDate inventoryDate;

    @Getter
    @Setter
    @Column(name = "total_count", nullable = false)
    private Integer totalCount;

    @Getter
    @Setter
    @Column(name = "booked_count", nullable = false)
    private Integer bookedCount = 0;

    public InventoryEntity() {}

    public InventoryEntity(RoomTypeEntity roomType, LocalDate inventoryDate, Integer totalCount, Integer bookedCount) {
        this.roomType = roomType;
        this.inventoryDate = inventoryDate;
        this.totalCount = totalCount;
        this.bookedCount = bookedCount;
    }
}