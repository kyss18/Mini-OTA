package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.RoomImage;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Response DTO cho GET /api/v1/rooms/{id}.
// Đóng vai trò "allowlist": chỉ expose đúng các field public của Room, bỏ hẳn
// các quan hệ nhạy cảm/nặng (hotel, views, bookings, reviews, wishlist) mà trước
// đây phải dựa vào @JsonIgnore trên entity.
@Getter
@Setter
public class ResRoomDTo {
    private Long id;
    private String name;
    private BigDecimal price;
    private String thumbnail;
    private Integer capacity;
    private Boolean allowSmoking;
    private Boolean allowPets;
    private Boolean cancellationPolicy;
    private String description;

    // Giữ nguyên định dạng ngày như entity để response không đổi shape.
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Instant updatedAt;
    private String createdBy;
    private String updatedBy;

    private RoomType roomType;
    private List<Amenities> amenities;
    private List<RoomImage> images;
    // Tag khuyến mãi đang hiệu lực/sắp tới của phòng (docs/modules/Discount/
    // DISCOUNT_API.md mục 4). Không có thì [] (không null).
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    // true nếu room này nằm trong wishlist của user đang gọi (request có bearer
    // token hợp lệ); false nếu khách vãng lai hoặc user chưa lưu phòng này.
    private Boolean wishlisted;

    // Booking window — tính lại mỗi lần fetch room:
    //   minDate = now + 36h, maxDate = now + 2 tháng.
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate minDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate maxDate;

    // Các khoảng ngày đã có booking, cắt về trong [minDate, maxDate]. Booking
    // nằm hoàn toàn ngoài window thì không xuất hiện ở đây.
    private List<ResUnavailableRange> unavailableRanges;
}
