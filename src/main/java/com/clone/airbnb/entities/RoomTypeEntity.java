package com.clone.airbnb.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

@Entity(name = "room_types")
public class RoomTypeEntity {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "room_type_id", nullable = false, updatable = false)
    private UUID roomTypeId;

    @Getter
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "listing_id", nullable = false)
    private ListingEntity listing;

    @Getter
    @Setter
    @Column(name = "type_name", nullable = false, length = 100)
    private String typeName;

    @Getter
    @Setter
    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice;

    @Getter
    @Setter
    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Getter
    @Setter
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Getter
    @Setter
    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<PhysicalUnitEntity> physicalUnits;

    @Getter
    @Setter
    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<InventoryEntity> inventory;

    @Getter
    @Setter
    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<PhotoEntity> photos;

    public RoomTypeEntity() {}

    public RoomTypeEntity(ListingEntity listing, String typeName, BigDecimal basePrice,
                          Integer capacity, Integer quantity) {
        this.listing = listing;
        this.typeName = typeName;
        this.basePrice = basePrice;
        this.capacity = capacity;
        this.quantity = quantity;
    }
}