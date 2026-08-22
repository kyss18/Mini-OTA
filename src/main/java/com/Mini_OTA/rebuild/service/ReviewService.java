package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Review.CreateReviewRequest;
import com.Mini_OTA.rebuild.domain.request.Review.UpdateReviewRequest;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.ReviewRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final HotelRepository hotelRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;

    public ReviewService(ReviewRepository reviewRepository, HotelRepository hotelRepository, UserRepository userRepository, RoomRepository roomRepository) {
        this.reviewRepository = reviewRepository;
        this.hotelRepository = hotelRepository;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
    }
    public Review create_hotel_review(CreateReviewRequest createReviewRequest,Long id) throws NotFound{
        /*
            1.check if hotel exist
            get hotel by id
            2.create review
                    */
        Optional<Hotel> optionalHotel=hotelRepository.findById(id);
        Hotel hotel=optionalHotel.orElseThrow(()->new NotFound("Hotel not found"));
        //querry User by id
        Long user_id= JwtUtils.getIdUserLogin();
        User user= this.userRepository.getReferenceById(user_id);
        Review review=new Review();
        review.setHotel(hotel);
        review.setComment(createReviewRequest.getComment());
        review.setRating(createReviewRequest.getRating());
        review.setUser(user);
        return reviewRepository.save(review);
    }
    public Review create_room_review(CreateReviewRequest createReviewRequest,Long id) throws NotFound{
        /*
            1.check if room exist
            get room by id
            2.create review
                    */
        Optional<Room> optionalRoom=roomRepository.findById(id);
        Room room=optionalRoom.orElseThrow(()->new NotFound("Room not found"));
        //querry User by id
        Long user_id= JwtUtils.getIdUserLogin();
        User user= this.userRepository.getReferenceById(user_id);
        Review review=new Review();
        review.setRoom(room);
        review.setComment(createReviewRequest.getComment());
        review.setRating(createReviewRequest.getRating());
        review.setUser(user);
        return reviewRepository.save(review);
    }
    public Review fetch_review(Long id) throws NotFound{
        Optional<Review> optionalReview=reviewRepository.findById(id);
        if (optionalReview.isPresent()){
            return optionalReview.get();
        }
        else {
            throw new NotFound("Review not found");
        }
    }

    public void delete_review(Long id) throws NotFound, Forbidden{
        Long user_id= JwtUtils.getIdUserLogin();
        User currentUser = userRepository.findById(user_id)
                .orElseThrow(() -> new NotFound("User not found"));
        Review review=this.reviewRepository.findById(id)
                .orElseThrow(()->new NotFound("Review not found"));
        if (review.getUser().getId().equals(user_id)|| currentUser.getRole() == RoleEnum.ADMIN){

            this.reviewRepository.deleteById(id);
            return;
        }
        throw new Forbidden("You are not authorized to delete this review");
    }
    public List<Review> getHotelReview(Long id) throws NotFound{
        Hotel hotel= hotelRepository.findById(id).orElseThrow(()->new NotFound("Hotel not found"));
        return hotel.getReviews();
    }
    public List<Review> getRoomReview(Long id) throws NotFound{
        Room room= roomRepository.findById(id).orElseThrow(()->new NotFound("Room not found"));
        return room.getReviews();
    }
    public Review update(Long id, UpdateReviewRequest updateReviewRequest) throws NotFound, Forbidden{
        Long user_id= JwtUtils.getIdUserLogin();
        Review review=this.reviewRepository.findById(id).orElseThrow(()->new NotFound("Review not found"));

        if (review.getUser().getId()!=user_id){
            throw new Forbidden("You are not authorized to update this review");
        }
        if (updateReviewRequest.getComment() != null) {
                review.setComment(updateReviewRequest.getComment());
            }
            if (updateReviewRequest.getRating() != null) {
                review.setRating(updateReviewRequest.getRating());
            }
        return this.reviewRepository.save(review);
    }

}
