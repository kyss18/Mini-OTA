package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
    @JsonIgnore
    private Room room;

}
