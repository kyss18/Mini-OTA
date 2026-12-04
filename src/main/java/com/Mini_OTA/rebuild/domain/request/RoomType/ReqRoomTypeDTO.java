package com.Mini_OTA.rebuild.domain.request.RoomType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

// Body của POST /api/manager/room-types và PUT /api/manager/room-types/{id}
// (PUT = thay toàn bộ). KHÔNG có hotelId/id/audit/averagePrice — client gửi
// thì Jackson bỏ qua (field lạ). Setter tự trim chuỗi (rỗng sau trim = null)
// và khử trùng danh sách TRƯỚC khi Bean Validation chạy.
@Getter
public class ReqRoomTypeDTO {
    @NotBlank(message = "name is required")
    @Size(max = 100, message = "name must be at most 100 characters")
    private String name;

    @NotNull(message = "price is required")
    @DecimalMin(value = "0", inclusive = false, message = "price must be greater than 0")
    @Digits(integer = 15, fraction = 2, message = "price must have at most 2 decimal places")
    private BigDecimal price;

    @NotNull(message = "capacity is required")
    @Min(value = 1, message = "capacity must be between 1 and 20")
    @Max(value = 20, message = "capacity must be between 1 and 20")
    private Integer capacity;

    // null = false (service gán mặc định)
    private Boolean allowSmoking;
    private Boolean allowPets;
    private Boolean cancellationPolicy;

    @Size(max = 2000, message = "description must be at most 2000 characters")
    private String description;

    @Size(max = 500, message = "thumbnail must be at most 500 characters")
    private String thumbnail;

    @Size(max = 20, message = "images must have at most 20 items")
    private List<@Size(max = 500, message = "each image must be at most 500 characters") String> images = new ArrayList<>();

    // Chỉ nhận tiện nghi scope = ROOM; id lạ / sai scope -> 400 ở service.
    private List<Long> amenityIds = new ArrayList<>();

    public void setName(String name) {
        this.name = trimToNull(name);
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public void setAllowSmoking(Boolean allowSmoking) {
        this.allowSmoking = allowSmoking;
    }

    public void setAllowPets(Boolean allowPets) {
        this.allowPets = allowPets;
    }

    public void setCancellationPolicy(Boolean cancellationPolicy) {
        this.cancellationPolicy = cancellationPolicy;
    }

    public void setDescription(String description) {
        this.description = trimToNull(description);
    }

    public void setThumbnail(String thumbnail) {
        this.thumbnail = trimToNull(thumbnail);
    }

    // Trim từng ảnh, bỏ ảnh rỗng, giữ thứ tự (ảnh trùng URL chỉ giữ 1).
    public void setImages(List<String> images) {
        List<String> result = new ArrayList<>();
        if (images != null) {
            for (String image : images) {
                String trimmed = trimToNull(image);
                if (trimmed != null && !result.contains(trimmed)) {
                    result.add(trimmed);
                }
            }
        }
        this.images = result;
    }

    // Khử trùng + bỏ null; null/[] = không có tiện nghi nào.
    public void setAmenityIds(List<Long> amenityIds) {
        this.amenityIds = amenityIds == null ? new ArrayList<>()
                : new ArrayList<>(new LinkedHashSet<>(amenityIds.stream().filter(Objects::nonNull).toList()));
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
