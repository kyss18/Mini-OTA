package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {
    @GetMapping("/hi")
    @ResponseBody
    @ApiMessage("hello")
    public ResponseEntity<Integer> hello() throws ExceptMessage{
        return ResponseEntity.ok(89);
    }
}
