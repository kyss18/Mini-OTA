package com.Mini_OTA.rebuild.domain;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name="discount_details")
@Data
public class DiscountDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DiscountDetailID")
    private Long id;
    @ManyToOne
    @JoinColumn(name = "DiscountID")
    private Discounts discounts;

    @OneToOne
    @JoinColumn(name = "RoomID")
    private Room room;

}
