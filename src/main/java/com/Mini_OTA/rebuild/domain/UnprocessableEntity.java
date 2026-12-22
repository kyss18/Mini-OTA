package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.UnprocessableEntityException;

// Request hợp lệ về cú pháp nhưng mâu thuẫn với dữ liệu đã có (vd dùng lại
// Idempotency-Key cho phòng/ngày khác) -> 422. Legacy name kept for compatibility.
public class UnprocessableEntity extends UnprocessableEntityException {
    public UnprocessableEntity(String message) {
        super(message);
    }
}
