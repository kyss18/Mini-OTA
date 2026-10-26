package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Entity
@Table(name="views")
@Data
public class View {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String name;
    @Column(nullable = false)
    private String icon;

    // Loại phòng đang dùng hướng nhìn này (gắn theo loại phòng, không theo từng phòng).
    @ManyToMany(mappedBy = "views")
    @JsonIgnore
    private List<RoomType> roomTypes;
}
