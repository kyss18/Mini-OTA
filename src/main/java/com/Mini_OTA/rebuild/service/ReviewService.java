package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Review.CreateReviewRequest;
import com.Mini_OTA.rebuild.domain.request.Review.UpdateReviewRequest;
import com.Mini_OTA.rebuild.error.exception.ForbiddenException;
import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.ReviewRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.base.BaseCrudService;
import com.Mini_OTA.rebuild.service.crud.ReviewCrud;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class ReviewService extends BaseCrudService<Review, Long, CreateReviewRequest, UpdateReviewRequest, Review, Review>
        implements ReviewCrud {
    private final ReviewRepository reviewRepository;
    private final HotelRepository hotelRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;

    public ReviewService(ReviewRepository reviewRepository, HotelRepository hotelRepository, UserRepository userRepository, RoomRepository roomRepository) {
        super(reviewRepository);
        this.reviewRepository = reviewRepository;
        this.hotelRepository = hotelRepository;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    @Transactional
    public Review create_hotel_review(CreateReviewRequest request, Long id) {
        Hotel hotel = this.hotelRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
        Review review = newReview(request);
        review.setHotel(hotel);
        return this.reviewRepository.save(review);
    }

    @Override
    @Transactional
    public Review create_room_review(CreateReviewRequest request, Long id) {
        Room room = this.roomRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        Review review = newReview(request);
        review.setRoom(room);
        return this.reviewRepository.save(review);
    }

    private Review newReview(CreateReviewRequest request) {
        User user = this.userRepository.getReferenceById(JwtUtils.getIdUserLogin());
        Review review = new Review();
        review.setComment(request.getComment());
        review.setRating(request.getRating());
        review.setUser(user);
        return review;
    }

    @Override
    public Review create(CreateReviewRequest request) {
        throw new UnsupportedOperationException("ReviewService.create(req) is not supported; use create_hotel_review or create_room_review");
    }

    @Override
    protected Review toEntity(CreateReviewRequest request) {
        throw new UnsupportedOperationException("ReviewService.create(req) is not supported; use create_hotel_review or create_room_review");
    }

    @Override
    public Page<Review> findAll(Pageable pageable) {
        throw new UnsupportedOperationException("ReviewService.findAll(Pageable) is not supported; use getHotelReview or getRoomReview");
    }

    @Override
    protected Review getEntity(Long id) {
        return this.reviewRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    @Override
    protected void validateUpdate(Review review, UpdateReviewRequest request) {
        Long userId = JwtUtils.getIdUserLogin();
        if (!Objects.equals(review.getUser().getId(), userId)) {
            throw new ForbiddenException("You are not authorized to update this review");
        }
    }

    @Override
    protected void updateEntity(Review review, UpdateReviewRequest request) {
        if (request.getComment() != null) {
            review.setComment(request.getComment());
        }
        if (request.getRating() != null) {
            review.setRating(request.getRating());
        }
    }

    @Override
    protected void validateDelete(Review review) {
        Long userId = JwtUtils.getIdUserLogin();
        User currentUser = this.userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!review.getUser().getId().equals(userId) && !currentUser.isAdmin()) {
            throw new ForbiddenException("You are not authorized to delete this review");
        }
    }

    @Override
    protected Review toWriteResponse(Review review) {
        return review;
    }

    @Override
    protected Review toReadResponse(Review review) {
        return review;
    }

    @Override
    public List<Review> getHotelReview(Long id) {
        Hotel hotel = this.hotelRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
        return hotel.getReviews();
    }

    @Override
    public List<Review> getRoomReview(Long id) {
        Room room = this.roomRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        return room.getReviews();
    }
}
