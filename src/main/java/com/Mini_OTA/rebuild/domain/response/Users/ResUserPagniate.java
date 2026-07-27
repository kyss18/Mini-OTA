package com.Mini_OTA.rebuild.domain.response.Users;

import com.Mini_OTA.rebuild.domain.Meta;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
@Getter
@Setter
public class ResUserPagniate {
    private Meta meta;
    private List<ResUser> result;
}
