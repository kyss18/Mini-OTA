package com.Mini_OTA.rebuild.domain;

// Phát ra sau khi 1 ảnh PANORAMA được confirm và lưu DB. Module media chỉ
// "thông báo" — ai quan tâm (vd. module tour tự sinh scene cho ảnh này) tự lắng
// nghe, nên media không phụ thuộc ngược vào tour.
public record PanoramaConfirmedEvent(String mediaId) {
}
