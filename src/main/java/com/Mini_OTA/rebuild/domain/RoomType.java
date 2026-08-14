package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Entity
@Table(name="room_types")
@Data
public class RoomType {
    @Id
    @GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;
    private String roomTypeName;

    @OneToMany(mappedBy = "roomType",cascade = CascadeType.REMOVE)
    private List<Room> rooms;
}
