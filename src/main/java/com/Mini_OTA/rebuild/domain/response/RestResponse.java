package com.Mini_OTA.rebuild.domain.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

public class RestResponse<T> {
    private int statuscode;
    private Object error;
    private String message;
    private T data;


}
