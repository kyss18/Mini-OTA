package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.View.ResViewDTO;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Response công khai GET /api/v1/rooms/{id} và từng phần tử của
// GET /api/v1/hotel/{id_hotel}/rooms. Giá/đêm + ảnh là của phòng; tiện
// nghi/chính sách nằm trong roomType (ResRoomTypeDTO đầy đủ). minDate/maxDate/unavailableRanges chỉ có ở
// GET /rooms/{id}, ở danh sách là null.
@Getter
@Setter
public class ResRoomDetailDTO {
    private Long id;
    private String roomNumber;
    private Integer floor;
    private RoomStatus status;
    private BigDecimal price;
    private List<String> images = new ArrayList<>();
    private ResRoomTypeDTO roomType;
    private List<ResViewDTO> views = new ArrayList<>();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Instant updatedAt;
    private String createdBy;
    private String updatedBy;

    // Tag khuyến mãi đang hiệu lực/sắp tới của phòng (Discount vẫn gắn theo
    // Room). Không có thì [] (không null).
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    // true nếu phòng nằm trong wishlist của user đang gọi; false nếu khách vãng lai.
    private Boolean wishlisted;

    // Booking window — tính lại mỗi lần fetch room: minDate = now + 36h, maxDate = now + 2 tháng.
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate minDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate maxDate;

    // Các khoảng ngày đã có booking, cắt về trong [minDate, maxDate].
    private List<ResUnavailableRange> unavailableRanges;
}
