package com.Mini_OTA.rebuild.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

// 1 scene = 1 ảnh 360° (một media_assets kind PANORAMA) nằm trong đồ thị tour
// của 1 hotel. room == null: scene cấp hotel (hành lang, sảnh...); room != null:
// scene của phòng đó (phòng khách, phòng ngủ, phòng tắm...). roomType luôn đi theo
// room.roomType (null với scene cấp hotel) — TourService/RoomService tự gán.
//
// Khoá ngoại media/hotel/room đều ON DELETE CASCADE ở tầng DB (@OnDelete): xoá ảnh
// panorama / xoá room / xoá hotel thì scene (và kéo theo hotspot của nó) tự
// biến mất, không cần MediaService/RoomService biết gì về module tour.
@Entity
@Table(name = "panorama_scenes")
@Getter
@Setter
public class PanoramaScene {
    // UUID do TourService sinh — assigned identifier, cùng kiểu MediaAsset.id.
    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "media_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private MediaAsset media;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Hotel hotel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Room room;

    // Xoá loại phòng không kéo theo scene (SET NULL).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private RoomType roomType;

    // Song ngữ: nameEn để trống thì FE tự lùi về nameVi.
    @Column(nullable = false)
    private String nameVi;
    private String nameEn;

    // Scene mở đầu của "phạm vi" chứa nó: đúng 1 scene entry cho hotel
    // (room == null) và đúng 1 scene entry cho mỗi room — do TourService giữ
    // (MySQL không có unique index cho cột NULL nên không ép ở tầng DB).
    private boolean entry;

    private int sortOrder;
}
