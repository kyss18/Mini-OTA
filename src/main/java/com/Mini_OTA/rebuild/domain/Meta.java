package com.Mini_OTA.rebuild.domain;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Meta {
    private Integer current;
    private Integer pageSize;
    private Integer totalPages;
    private Long total;
}
