package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.constant.HotspotType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

// 1 hotspot = 1 điểm bấm được trên mặt cầu panorama của `scene`. NAVIGATION là
// một CẠNH CÓ HƯỚNG scene -> targetScene (chiều ngược lại là hotspot riêng).
@Entity
@Table(name = "panorama_hotspots")
@Getter
@Setter
public class PanoramaHotspot {
    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scene_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private PanoramaScene scene;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HotspotType type;

    // Vị trí trên mặt cầu, đơn vị ĐỘ. yaw: góc xoay ngang (0 = hướng +X, tăng
    // dần về phía +Z); pitch: góc ngẩng/cúi (−90 thẳng xuống, 0 ngang tầm mắt,
    // +90 thẳng lên). Cùng quy ước lon/lat của viewer three.js.
    @Column(nullable = false)
    private double yaw;
    @Column(nullable = false)
    private double pitch;

    @Column(nullable = false)
    private String nameVi;
    private String nameEn;

    @Column(columnDefinition = "TEXT")
    private String descriptionVi;
    @Column(columnDefinition = "TEXT")
    private String descriptionEn;

    // Chỉ NAVIGATION. Xoá scene đích thì hotspot trỏ tới nó cũng bị xoá theo.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_scene_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private PanoramaScene targetScene;

    private int sortOrder;
}
