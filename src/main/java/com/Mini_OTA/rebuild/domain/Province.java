package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name="provinces")
public class Province {
    // id = mã hành chính VN thật (Code từ vn-provinces-wards.json, vd. "01"
    // = Hà Nội) — KHÔNG dùng id tự tăng nữa (FE/BE giờ dùng chung 1 nguồn id
    // duy nhất thay vì 2 hệ lệch nhau — xem StartupRunner.seedHotelsAndRooms
    // và src/data/vn-provinces-wards.json ở frontend). Assigned identifier —
    // không @GeneratedValue, giá trị gán tay lúc seed/tạo mới.
    @Id
    private String id;
    private String name;
    @OneToMany(mappedBy = "province",fetch = FetchType.LAZY)
    @JsonIgnore
    private Set<Ward> wards;

//    @OneToMany(mappedBy = "province",fetch = FetchType.LAZY)
//    @JsonIgnore
//    private List<Hotel> hotels;
}
