package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.awt.*;
import java.util.List;

@Entity
@Table(name="amenities")
@Data
public class Amenities {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String name;
    @Column(nullable = false)
    private String icon;

    // Loại phòng đang dùng tiện nghi này (tiện nghi gắn theo loại phòng, không theo từng phòng).
    @ManyToMany(mappedBy = "amenities")
    @JsonIgnore
    private List<RoomType> roomTypes;
}
