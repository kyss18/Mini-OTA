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

    // Bắt buộc @JsonIgnore — vừa bỏ @JsonIgnore ở Room.roomType (xem Room.java)
    // để lộ label loại phòng cho trang công khai, nếu KHÔNG chặn chiều
    // ngược lại này thì Jackson serialize vòng lặp vô hạn Room->RoomType->
    // rooms->Room->... (StackOverflowError ngay request đầu tiên).
    @OneToMany(mappedBy = "roomType",cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Room> rooms;
}
