package com.Mini_OTA.rebuild.domain;

import lombok.Data;

import java.util.List;
@Data
public class ExceptionMessageArrayList extends RuntimeException {
  private List<String> errors;
  // true = Global_exception luôn trả "error" là mảng, kể cả khi chỉ có 1 lỗi
  // (hợp đồng validation của Discount, docs/modules/Discount/DISCOUNT_API.md
  // mục 3.6). false (mặc định, hành vi cũ) = 1 lỗi thì trả chuỗi.
  private boolean alwaysArray;
  public ExceptionMessageArrayList(List<String> errors) {
        super();
        this.errors = errors;
    }
  public ExceptionMessageArrayList(List<String> errors, boolean alwaysArray) {
        super();
        this.errors = errors;
        this.alwaysArray = alwaysArray;
    }
  public List<String> getErrors() {

    return errors;

  }
}
