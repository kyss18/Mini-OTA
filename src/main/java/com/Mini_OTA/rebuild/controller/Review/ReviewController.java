package com.Mini_OTA.rebuild.controller.Review;

import com.Mini_OTA.rebuild.service.ReviewService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    private final ReviewService reviewService;
    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }
    @PostMapping("/hotels/{}/reviews")
    @ResponseBody
    @ApiMessage("Create a review hotel")
    public void create_view_hotel(){}


    @DeleteMapping("/reviews/{id}")
    @ResponseBody
    @ApiMessage("Delete a review")
    public void delete(){}

    @PutMapping("/reviews")
    @ResponseBody
    @ApiMessage("Update a review")
    public void update(){}
    @GetMapping("/reviews")
    @ResponseBody
    @ApiMessage("Get all reviews")
    public void get(){}
    @GetMapping("/reviews/{id}")
    @ResponseBody
    @ApiMessage("Get a review")
    public void getid(){}

}
