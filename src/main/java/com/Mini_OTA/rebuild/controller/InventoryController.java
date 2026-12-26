package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.response.Inventory.ResInventoryDTO;
import com.Mini_OTA.rebuild.service.InventoryService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/manager")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAuthority('BOOKING_READ_HOTEL')")
    @ApiMessage("Get room inventory of my hotel")
    public ResponseEntity<List<ResInventoryDTO>> getMine(
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(this.inventoryService.getMine(from, to));
    }
}
