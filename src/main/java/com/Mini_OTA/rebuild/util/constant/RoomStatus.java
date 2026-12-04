package com.Mini_OTA.rebuild.util.constant;

// Trạng thái của 1 phòng vật lý (Room). MAINTENANCE = đang bảo trì, không
// tính vào số phòng trống (RoomRepository.findAvailable).
public enum RoomStatus {
    AVAILABLE, MAINTENANCE
}
