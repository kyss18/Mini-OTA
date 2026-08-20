package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name="discount_details")
@Data
public class DiscountDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DiscountDetailID")
    private Long id;

    @Column(name = "StartDate", nullable = false)

    private LocalDate startDate;

    @Column(name = "EndDate", nullable = false)

    private LocalDate endDate;
    @ManyToOne
    @JoinColumn(name = "DiscountID")
    private Discounts discounts;

    @ManyToOne
    @JoinColumn(name = "RoomID")
    @JsonIgnore
    private Room room;

}
