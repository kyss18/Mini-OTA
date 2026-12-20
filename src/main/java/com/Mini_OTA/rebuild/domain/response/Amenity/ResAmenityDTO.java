package com.Mini_OTA.rebuild.domain.response.Amenity;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Tiện nghi gọn trong response loại phòng / hotel (không kèm back-reference).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResAmenityDTO {
    private Long id;
    private String name;
    private String icon;
    private AmenityScope scope;

    public static ResAmenityDTO from(Amenities a) {
        return new ResAmenityDTO(a.getId(), a.getName(), a.getIcon(), a.getScope());
    }
}
