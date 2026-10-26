package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

// Loại phòng của 1 khách sạn (mỗi hotel tự định nghĩa, vd. "Deluxe hướng biển").
// Giữ toàn bộ thông tin chung của các phòng cùng loại — sức chứa, chính sách,
// tiện nghi, hướng nhìn. Room chỉ còn những gì khác nhau giữa từng phòng: tên/số
// phòng, giá, mô tả, ảnh (xem Room).
//
// @Getter/@Setter thay vì @Data: @Data sinh equals/hashCode duyệt cả các
// collection lazy (rooms, amenities...) -> load thừa / đệ quy vô hạn.
@Entity
@Table(name = "room_types")
@Getter
@Setter
public class RoomType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String roomTypeName;

    // Số khách tối đa của 1 phòng thuộc loại này.
    private Integer capacity;
    private Boolean allowSmoking;
    private Boolean allowPets;
    private Boolean cancellationPolicy;

    // Không trả cả object Hotel — chỉ hotelId (getHotelId bên dưới).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id")
    @JsonIgnore
    private Hotel hotel;

    // Tiện nghi / hướng nhìn là danh mục DÙNG CHUNG do admin quản lý; loại
    // phòng chỉ chọn từ danh mục đó.
    @ManyToMany
    @JoinTable(name = "room_type_amenities",
            joinColumns = @JoinColumn(name = "room_type_id"),
            inverseJoinColumns = @JoinColumn(name = "amenity_id"))
    private List<Amenities> amenities;

    @ManyToMany
    @JoinTable(name = "room_type_views",
            joinColumns = @JoinColumn(name = "room_type_id"),
            inverseJoinColumns = @JoinColumn(name = "view_id"))
    private List<View> views;

    // KHÔNG cascade REMOVE: xoá loại phòng còn phòng thì RoomTypeService chặn 409,
    // không âm thầm xoá luôn các phòng. @JsonIgnore chặn vòng lặp Room -> RoomType -> rooms.
    @OneToMany(mappedBy = "roomType", fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Room> rooms;

    // hotel là proxy lazy — getId() trên proxy không cần query.
    @JsonProperty("hotelId")
    public Long getHotelId() {
        return hotel == null ? null : hotel.getId();
    }
}
