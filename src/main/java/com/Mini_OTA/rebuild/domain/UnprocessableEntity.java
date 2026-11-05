package com.Mini_OTA.rebuild.domain;

// Request hợp lệ về cú pháp nhưng mâu thuẫn với dữ liệu đã có (vd dùng lại
// Idempotency-Key cho phòng/ngày khác) -> 422.
public class UnprocessableEntity extends RuntimeException {
    public UnprocessableEntity(String message) {
        super(message);
    }
}
