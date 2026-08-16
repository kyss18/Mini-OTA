package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name="discounts")
@Data
public class Discounts {
    @Id

    @GeneratedValue(strategy = GenerationType.IDENTITY)

    @Column(name = "DiscountID")

    private Long id;

    @Column(name = "DiscountPercent", nullable = false)

    private Integer discountPercent;

    @Column(name = "StartDate", nullable = false)

    private LocalDate startDate;

    @Column(name = "EndDate", nullable = false)

    private LocalDate endDate;

    @OneToMany(mappedBy = "discounts",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<DiscountDetail> details;
}
