package com.Mini_OTA.rebuild.domain;

import lombok.Data;

import java.util.List;
@Data
public class ExceptionMessageArrayList extends RuntimeException {
  private List<String> errors;
  public ExceptionMessageArrayList(List<String> errors) {
        super();
        this.errors = errors;
    }
  public List<String> getErrors() {

    return errors;

  }
}
