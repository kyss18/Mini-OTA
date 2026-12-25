package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.audit.BaseAuditEntity;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "rooms",
        uniqueConstraints = @UniqueConstraint(name = "uk_rooms_hotel_room_number", columnNames = {"hotel_id", "room_number"}))
@Getter
@Setter
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Room extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, length = 20)
    private String roomNumber;

    private Integer floor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.AVAILABLE;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    @JsonIgnore
    private Hotel hotel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @ManyToMany
    @JoinTable(name = "room_views", joinColumns = @JoinColumn(name = "room_id"), inverseJoinColumns = @JoinColumn(name = "view_id"))
    @JsonIgnore
    private Set<View> views = new HashSet<>();

    @Transient
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Wishlist> wishlist;

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @JsonIgnore
    private List<BookingRoom> bookingRooms;

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<Review> reviews;

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC")
    @JsonIgnore
    private List<PanoramaScene> panoramaScenes = new ArrayList<>();

    public static String displayName(Room room) {
        if (room == null) {
            return null;
        }
        String typeName = room.getRoomType() == null ? null : room.getRoomType().getName();
        return typeName == null ? room.getRoomNumber() : typeName + " - " + room.getRoomNumber();
    }

    @Override
    protected void onCreate() {
        super.onCreate();
        if (this.status == null) {
            this.status = RoomStatus.AVAILABLE;
        }
    }

    @Override
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "America/Los_Angeles")
    public Instant getCreatedAt() {
        return super.getCreatedAt();
    }

    @Override
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    public Instant getUpdatedAt() {
        return super.getUpdatedAt();
    }
}
