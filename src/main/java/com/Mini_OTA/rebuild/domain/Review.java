package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name="reviews")
@Data
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Integer rating;
    private String comment;
    private Instant createdAt;

    @ManyToOne
    @JoinColumn(name = "user_id",nullable = false)

    private User user;
    @ManyToOne
    @JoinColumn(name = "room_id")

    private Room room;
    @ManyToOne
    @JoinColumn(name = "hotel_id")

    private Hotel hotel;


    @PrePersist
    public void prePersist(){
        this.createdAt = Instant.now();
    }
}
