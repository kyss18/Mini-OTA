package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.Review;
import com.Mini_OTA.rebuild.domain.request.Review.CreateReviewRequest;
import com.Mini_OTA.rebuild.domain.request.Review.UpdateReviewRequest;
import com.Mini_OTA.rebuild.service.base.CrudService;

import java.util.List;

/**
 * What ReviewController sees of ReviewService. Blocked: {@code create(req)} (a review
 * needs a hotel or room id: use {@link #create_hotel_review} / {@link #create_room_review})
 * and {@code findAll(Pageable)}.
 */
public interface ReviewCrud extends CrudService<Long, CreateReviewRequest, UpdateReviewRequest, Review, Review> {
    Review create_hotel_review(CreateReviewRequest request, Long hotelId);

    Review create_room_review(CreateReviewRequest request, Long roomId);

    List<Review> getHotelReview(Long hotelId);

    List<Review> getRoomReview(Long roomId);
}
