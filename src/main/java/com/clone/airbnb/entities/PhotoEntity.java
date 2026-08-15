package com.clone.airbnb.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

@Entity(name = "photos")
public class PhotoEntity {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "photo_id", nullable = false, updatable = false)
    private UUID photoId;

    @Getter
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "listing_id", nullable = false)
    private ListingEntity listing;

    @Getter
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id")
    private RoomTypeEntity roomType;

    @Getter
    @Setter
    @Column(name = "category", nullable = false, length = 50)
    private String category;

    public PhotoEntity() {}

    public PhotoEntity(ListingEntity listing, RoomTypeEntity roomType, String category) {
        this.listing = listing;
        this.roomType = roomType;
        this.category = category;
    }
}