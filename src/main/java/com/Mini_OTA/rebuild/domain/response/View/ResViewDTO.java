package com.Mini_OTA.rebuild.domain.response.View;

import com.Mini_OTA.rebuild.domain.View;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// View gọn trong response phòng / loại phòng (không kèm danh sách phòng).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResViewDTO {
    private Long id;
    private String name;
    private String icon;

    public static ResViewDTO from(View v) {
        return new ResViewDTO(v.getId(), v.getName(), v.getIcon());
    }
}
