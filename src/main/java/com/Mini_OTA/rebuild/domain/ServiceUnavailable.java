package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ServiceUnavailableException;

// Dịch vụ ngoài (Stripe) tạm thời không gọi được -> 503, client thử lại sau.
// Legacy name kept for compatibility.
public class ServiceUnavailable extends ServiceUnavailableException {
    public ServiceUnavailable(String message) {
        super(message);
    }
}
