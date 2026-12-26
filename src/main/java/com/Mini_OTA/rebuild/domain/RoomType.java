package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.audit.BaseAuditEntity;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "room_types",
        uniqueConstraints = @UniqueConstraint(name = "uk_room_types_hotel_name", columnNames = {"hotel_id", "name"}))
@Getter
@Setter
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class RoomType extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(precision = 17, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Boolean allowSmoking = false;
    @Column(nullable = false)
    private Boolean allowPets = false;
    @Column(nullable = false)
    private Boolean cancellationPolicy = false;

    @Column(length = 2000)
    private String description;

    @Column(length = 500)
    private String thumbnail;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    @JsonIgnore
    private Hotel hotel;

    @ManyToMany
    @JoinTable(name = "room_type_amenities",
            joinColumns = @JoinColumn(name = "room_type_id"),
            inverseJoinColumns = @JoinColumn(name = "amenity_id"))
    private Set<Amenities> amenities = new HashSet<>();

    @OneToMany(mappedBy = "roomType")
    @JsonIgnore
    private List<Room> rooms;

    @OneToMany(mappedBy = "roomType", fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC")
    @JsonIgnore
    private List<PanoramaScene> panoramaScenes = new ArrayList<>();

    @Transient
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();


}
