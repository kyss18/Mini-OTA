package com.Mini_OTA.rebuild.util.constant;

// THUMBNAIL: đúng 1 ảnh/owner — upload mới sẽ THAY THẾ ảnh cũ (xoá cả object
// R2 lẫn row DB cũ), áp dụng cho cả HOTEL lẫn ROOM.
// PANORAMA: nhiều ảnh 360/room (chỉ ROOM mới có, xem
// MediaService.validateKind) — thêm/xoá từng ảnh riêng lẻ, không thay thế.
public enum MediaKind {
    THUMBNAIL, PANORAMA
}
