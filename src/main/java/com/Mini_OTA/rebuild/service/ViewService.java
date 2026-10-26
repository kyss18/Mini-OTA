package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.request.View.ReqCreateViewDTO;
import com.Mini_OTA.rebuild.domain.request.View.ReqUpdateViewDTO;
import com.Mini_OTA.rebuild.repository.ViewRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ViewService {
    private final ViewRepository viewRepository;
    public ViewService(ViewRepository viewRepository) {
        this.viewRepository = viewRepository;
    }
    public View create(ReqCreateViewDTO reqCreateView)throws Exception{
        String nameDTO=reqCreateView.getName();
        String iconDTO=reqCreateView.getIcon();
        boolean is_exist=this.viewRepository.existsByNameAndIcon(nameDTO,iconDTO);
        if (is_exist){
            throw new Exception("View already exists");
        }
        View view=new View();
        view.setName(nameDTO);
        view.setIcon(iconDTO);
        return this.viewRepository.save(view);
    }
    public List<View> getAll(){
        return this.viewRepository.findAll();
    }
    public View update(ReqUpdateViewDTO reqUpdateViewDTO) throws ExceptMessage{
        Optional<View> optionalView=this.viewRepository.findById(reqUpdateViewDTO.getId());
        if (optionalView.isPresent()){
            View view=optionalView.get();
            view.setName(reqUpdateViewDTO.getName());
            view.setIcon(reqUpdateViewDTO.getIcon());
            return this.viewRepository.save(view);
        }
        else {
            throw new ExceptMessage("This view isn't exist");
        }
    }
    // Trả về các loại phòng vừa bị gỡ hướng nhìn này.
    public List<RoomType> delete(Long id) throws ExceptMessage{
        Optional<View> optionalView=this.viewRepository.findDetail(id);
        if (optionalView.isPresent()){
            View view=optionalView.get();
            List<RoomType> isDeleted= new ArrayList<>();
            List<RoomType> roomTypes=view.getRoomTypes();
            roomTypes.forEach(roomType -> {
                roomType.getViews().remove(view);
                isDeleted.add(roomType);
            });
            this.viewRepository.delete(view);
            return isDeleted;
        }
        else {
            throw new ExceptMessage("This view isn't exist");
        }
    }
    public List<View> create_list(List<ReqCreateViewDTO> listView) throws ExceptMessage{
        List<View> listViews=new ArrayList<>();
        listView.stream()
                .forEach(reqCreateViewDTO -> {
                    Boolean check_exist=this.viewRepository.existsByName((reqCreateViewDTO.getName()));
                    String nameDTO=reqCreateViewDTO.getName();
                    String iconDTO=reqCreateViewDTO.getIcon();
                    View view=new View();
                    view.setName(nameDTO);
                    view.setIcon(iconDTO);
                    View view1=this.viewRepository.save(view);
                    listViews.add(view1);
                });
        return listViews;
    }
}
