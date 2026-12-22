package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.BadRequestException;

import java.util.List;

// Legacy name kept for compatibility (400 BAD_REQUEST, message "Call API success").
// alwaysArray = true: Global_exception luôn trả "error" là mảng, kể cả khi chỉ có 1 lỗi
// (hợp đồng validation của Discount, docs/modules/Discount/DISCOUNT_API.md
// mục 3.6). false (mặc định, hành vi cũ) = 1 lỗi thì trả chuỗi.
// getErrors() / isAlwaysArray() are inherited from AppException.
public class ExceptionMessageArrayList extends BadRequestException {
    public ExceptionMessageArrayList(List<String> errors) {
        this(errors, false);
    }

    public ExceptionMessageArrayList(List<String> errors, boolean alwaysArray) {
        super(errors, "Call API success", alwaysArray);
    }
}
