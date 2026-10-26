package com.Mini_OTA.rebuild.controller.Views;

import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.domain.request.View.ReqCreateViewDTO;
import com.Mini_OTA.rebuild.domain.request.View.ReqUpdateViewDTO;
import com.Mini_OTA.rebuild.service.ViewService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ViewController {
    private final ViewService viewService;

    public ViewController(ViewService viewService) {
        this.viewService = viewService;
    }
    @PostMapping("/view")
    @PreAuthorize("hasAuthority('VIEW_CREATE')")
    @ResponseBody
    @ApiMessage("Create view")
    public ResponseEntity<View> create(@Valid @RequestBody ReqCreateViewDTO reqCreateViewDTO) throws Exception {
        return ResponseEntity.ok(this.viewService.create(reqCreateViewDTO));
    }
    @DeleteMapping("/view/{id}")
    @PreAuthorize("hasAuthority('VIEW_DELETE')")
    @ResponseBody
    @ApiMessage("Delete view")
    public ResponseEntity<List<RoomType>> delete(@PathVariable("id") Long id) throws Exception {

        return ResponseEntity.ok(this.viewService.delete(id));
    }
    @PutMapping("/view")
    @PreAuthorize("hasAuthority('VIEW_UPDATE')")
    @ResponseBody
    @ApiMessage("Update a view")
    public ResponseEntity<View> update(@Valid @RequestBody ReqUpdateViewDTO reqUpdateViewDTO) throws Exception {

        return ResponseEntity.ok(this.viewService.update(reqUpdateViewDTO));
    }
    // Public — cùng lý do ở AmenityController.get
    @GetMapping("/view")
    @ResponseBody
    @ApiMessage("Get all views")
    public ResponseEntity<List<View>> getAll() throws Exception {

        return ResponseEntity.ok(this.viewService.getAll());
    }
    @PostMapping("/viewlist")
    @PreAuthorize("hasAuthority('VIEW_CREATE')")
    @ResponseBody
    @ApiMessage("Create a list")
    public ResponseEntity<List<View>> create_a_list(@RequestBody List<ReqCreateViewDTO> listView) throws Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.viewService.create_list(listView));
    }

}
