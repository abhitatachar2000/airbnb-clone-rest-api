package com.clone.airbnb.entities;

import com.clone.airbnb.enums.ListingType;
import com.clone.airbnb.enums.PropertyType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

@Entity(name = "listing")
public class ListingEntity {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "listing_id", nullable = false, updatable = false)
    private UUID listingId;

    @Getter
    @Setter
    @Column(name = "host_id", nullable = false)
    private UUID hostId;

    @Getter
    @Setter
    @Column(name = "property_name", nullable = false, length = 150)
    private String propertyName;

    @Getter
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "property_type", nullable = false, length = 50)
    private PropertyType propertyType;

    @Getter
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "listing_type", nullable = false, length = 50)
    private ListingType listingType;

    @Getter
    @Setter
    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Getter
    @Setter
    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Getter
    @Setter
    @Column(name = "country", nullable = false, length = 100)
    private String country;

    @Getter
    @Setter
    @Column(name = "map_link", columnDefinition = "TEXT")
    private String mapLink;

    @Getter
    @Setter
    @Column(name = "amenities", columnDefinition = "TEXT")
    private String amenities;

    @Getter
    @Setter
    @OneToMany(mappedBy = "listing", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<RoomTypeEntity> roomTypes;

    @Getter
    @Setter
    @OneToMany(mappedBy = "listing", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<PhotoEntity> photos;

    public ListingEntity() {}

    public ListingEntity(UUID hostId, String propertyName, PropertyType propertyType, ListingType listingType,
                         String address, String city, String country, String mapLink, String amenities) {
        this.hostId = hostId;
        this.propertyName = propertyName;
        this.propertyType = propertyType;
        this.listingType = listingType;
        this.address = address;
        this.city = city;
        this.country = country;
        this.mapLink = mapLink;
        this.amenities = amenities;
    }
}