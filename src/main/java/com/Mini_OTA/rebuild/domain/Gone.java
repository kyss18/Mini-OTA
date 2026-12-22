package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.GoneException;

// Tài nguyên từng tồn tại nhưng không còn dùng được (vd booking của
// Idempotency-Key đã hết hạn / bị huỷ) -> 410. Legacy name kept for compatibility.
public class Gone extends GoneException {
    public Gone(String message) {
        super(message);
    }
}
