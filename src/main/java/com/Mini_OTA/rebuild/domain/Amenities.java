package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.audit.BaseAuditEntity;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "amenities",
        uniqueConstraints = @UniqueConstraint(name = "uk_amenities_name_scope", columnNames = {"name", "scope"}))
@Getter
@Setter
public class Amenities extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String icon;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AmenityScope scope = AmenityScope.ROOM;

    @ManyToMany(mappedBy = "amenities")
    @JsonIgnore
    private Set<RoomType> roomTypes = new HashSet<>();

    @ManyToMany(mappedBy = "amenities")
    @JsonIgnore
    private Set<Hotel> hotels = new HashSet<>();
}
