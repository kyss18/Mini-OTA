package com.Mini_OTA.rebuild.domain;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name="room_types")
@Data
public class RoomType {
    @Id
    @GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private com.Mini_OTA.rebuild.util.constant.RoomType roomTypeName;
}
