package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.audit.BaseAuditEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;


@Entity
@Table(name="reviews")
@Data
@EqualsAndHashCode(callSuper = false)
public class Review extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Integer rating;
    private String comment;

    @JsonIgnoreProperties({"email", "phone", "role", "roles", "createdBy", "updatedBy", "discounts", "hotel", "wishlist"})
    @ManyToOne
    @JoinColumn(name = "user_id",nullable = false)

    private User user;
    @ManyToOne
    @JoinColumn(name = "room_id")

    private Room room;
    @ManyToOne
    @JoinColumn(name = "hotel_id")

    private Hotel hotel;


}
