package com.Mini_OTA.rebuild.domain.response.Province;

// 1 tỉnh trong GET /provinces — id = mã tỉnh (Province.id, vd. "01", "US-CA").
// FE cần id để gọi /wards/provinces/{id} và lọc khách sạn; trả tên không
// thôi thì FE chỉ ghép được tỉnh có sẵn trong file dữ liệu VN của nó.
public record ResProvinceItemDTO(String id, String name) {
}
