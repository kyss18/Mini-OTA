package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.request.View.ReqCreateViewDTO;
import com.Mini_OTA.rebuild.domain.request.View.ReqUpdateViewDTO;
import com.Mini_OTA.rebuild.service.base.CrudService;

import java.util.List;

public interface ViewCrud extends CrudService<Long, ReqCreateViewDTO, ReqUpdateViewDTO, View, View> {
    List<View> getAll();

    List<Long> deleteAndDetach(Long id);

    List<View> create_list(List<ReqCreateViewDTO> requests);
}
