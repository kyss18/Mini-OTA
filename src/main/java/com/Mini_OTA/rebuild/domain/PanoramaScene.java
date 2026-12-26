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

@Entity
@Table(name = "panorama_scenes")
@Getter
@Setter
public class PanoramaScene {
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private RoomType roomType;

    @Column(nullable = false)
    private String nameVi;
    private String nameEn;

    private boolean entry;

    private int sortOrder;

    // Phương vị thật (độ, 0 = Bắc, tăng theo chiều kim đồng hồ) của yaw 0 trong ảnh này.
    // Mỗi ảnh có gốc yaw riêng, nên viewer cần cột này để giữ đúng hướng nhìn khi đổi
    // scene. null = chưa biết, viewer giữ nguyên con số yaw.
    private Double heading;
}
