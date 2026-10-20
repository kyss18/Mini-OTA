package com.Mini_OTA.rebuild.domain;

// Dịch vụ ngoài (Stripe) tạm thời không gọi được -> 503, client thử lại sau.
public class ServiceUnavailable extends RuntimeException {
    public ServiceUnavailable(String message) {
        super(message);
    }
}
