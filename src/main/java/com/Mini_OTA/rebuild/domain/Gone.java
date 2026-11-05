package com.Mini_OTA.rebuild.domain;

// Tài nguyên từng tồn tại nhưng không còn dùng được (vd booking của
// Idempotency-Key đã hết hạn / bị huỷ) -> 410.
public class Gone extends RuntimeException {
    public Gone(String message) {
        super(message);
    }
}
