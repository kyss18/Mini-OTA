package com.Mini_OTA.rebuild.controller.Review;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Review;
import com.Mini_OTA.rebuild.domain.request.Review.CreateReviewRequest;
import com.Mini_OTA.rebuild.domain.request.Review.UpdateReviewRequest;
import com.Mini_OTA.rebuild.service.ReviewService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    private final ReviewService reviewService;
    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }
    @PostMapping("/hotels/{hotel_id}/reviews")
    @PreAuthorize("hasAuthority('REVIEW_CREATE')")
    @ResponseBody
    @ApiMessage("Create a review hotel")
    public Review create_review_hotel(@Valid @PathVariable("hotel_id") Long hotel_id,
                                    @RequestBody CreateReviewRequest createReviewRequest){
        return this.reviewService.create_hotel_review(createReviewRequest,hotel_id);
    }

    @PostMapping("/rooms/{room_id}/reviews")
    @PreAuthorize("hasAuthority('REVIEW_CREATE')")
    @ResponseBody
    @ApiMessage("Create a review hotel")
    public Review create_review_room(@Valid @PathVariable("room_id") Long room_id,
                                    @RequestBody CreateReviewRequest createReviewRequest){
        return this.reviewService.create_room_review(createReviewRequest,room_id);
    }


    @DeleteMapping("/reviews/{id}")
    @PreAuthorize("hasAuthority('REVIEW_DELETE')")
    @ResponseBody
    @ApiMessage("Delete a review")
    public void delete(@PathVariable("id") Long id){
        this.reviewService.delete_review(id);
    }

    @PatchMapping("/reviews/{id}")
    @PreAuthorize("hasAuthority('REVIEW_UPDATE')")
    @ResponseBody
    @ApiMessage("Update a review")
    public Review update(@Valid @PathVariable("id") Long id,
                       @RequestBody UpdateReviewRequest updateReviewRequest) throws Exception{
        return this.reviewService.update(id,updateReviewRequest);
    }

    // Public — xem review khách sạn/phòng không cần đăng nhập, giống các API
    // xem hotel/room khác (xem SecurityConfig.PUBLIC_GET_ENDPOINTS). Viết
    // review (REVIEW_CREATE) vẫn giữ nguyên yêu cầu đăng nhập.
    @GetMapping("/hotels/{hotelId}/reviews")
    @ResponseBody
    @ApiMessage("Get hotel reviews")
    public List<Review> getHotelReviews(@PathVariable("hotelId") Long id) throws Exception{
        return  this.reviewService.getHotelReview(id);
    }

    @GetMapping("/rooms/{roomId}/reviews")
    @ResponseBody
    @ApiMessage("Get room reviews")
    public List<Review> getRoomReviews(@PathVariable("roomId") Long id) throws Exception{
        return  this.reviewService.getRoomReview(id);
    }
    @GetMapping("/reviews/{id}")
    @ResponseBody
    @ApiMessage("Get a review")
    public Review getid(@PathVariable("id") Long id){
        return this.reviewService.fetch_review(id);
    }

}
