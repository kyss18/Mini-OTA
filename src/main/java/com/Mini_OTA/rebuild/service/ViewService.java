package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.request.View.ReqCreateViewDTO;
import com.Mini_OTA.rebuild.domain.request.View.ReqUpdateViewDTO;
import com.Mini_OTA.rebuild.error.exception.BadRequestException;
import com.Mini_OTA.rebuild.error.exception.ConflictException;
import com.Mini_OTA.rebuild.repository.ViewRepository;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.ViewCrud;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ViewService extends BaseCrudService<View, Long, ReqCreateViewDTO, ReqUpdateViewDTO, View, View>
        implements ViewCrud {
    private final ViewRepository viewRepository;

    public ViewService(ViewRepository viewRepository) {
        super(viewRepository);
        this.viewRepository = viewRepository;
    }

    @Override
    protected View getEntity(Long id) {
        return this.viewRepository.findDetail(id)
                .orElseThrow(() -> new BadRequestException("This view isn't exist"));
    }

    @Override
    protected void validateCreate(ReqCreateViewDTO req) {
        if (this.viewRepository.existsByNameAndIcon(req.getName(), req.getIcon())) {
            throw new ConflictException("View already exists");
        }
    }

    @Override
    protected View toEntity(ReqCreateViewDTO req) {
        View view = new View();
        view.setName(req.getName());
        view.setIcon(req.getIcon());
        return view;
    }

    @Override
    protected void updateEntity(View view, ReqUpdateViewDTO req) {
        view.setName(req.getName());
        view.setIcon(req.getIcon());
    }

    @Override
    protected View toWriteResponse(View view) {
        return view;
    }

    @Override
    protected View toReadResponse(View view) {
        return view;
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("ViewService.delete(id) is not supported; use deleteAndDetach(id)");
    }

    @Override
    public List<View> getAll() {
        return this.viewRepository.findAll();
    }

    @Override
    @Transactional
    public List<Long> deleteAndDetach(Long id) {
        View view = getEntity(id);
        List<Long> roomIds = new ArrayList<>();
        for (Room room : view.getRooms()) {
            room.getViews().remove(view);
            roomIds.add(room.getId());
        }
        this.viewRepository.delete(view);
        return roomIds;
    }

    @Override
    public List<View> create_list(List<ReqCreateViewDTO> listView) {
        List<View> listViews = new ArrayList<>();
        for (ReqCreateViewDTO req : listView) {
            listViews.add(this.viewRepository.save(toEntity(req)));
        }
        return listViews;
    }
}
