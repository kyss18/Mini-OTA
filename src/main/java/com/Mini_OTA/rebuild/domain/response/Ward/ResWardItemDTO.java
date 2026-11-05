package com.Mini_OTA.rebuild.domain.response.Ward;

// 1 xã/phường trong GET /wards/provinces/{id} — id = mã (Ward.id). FE cần id
// để lọc khách sạn; xã ngoài file dữ liệu VN của FE (vd. California) chỉ có
// tên thì FE không ghép được mã.
public record ResWardItemDTO(String id, String name) {
}
