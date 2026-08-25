package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Entity
@Table(name="discounts")
@Data
public class Discounts {
    @Id

    @GeneratedValue(strategy = GenerationType.IDENTITY)

    @Column(name = "DiscountID")

    private Long id;
    @Column(name = "DiscountValue", nullable = false)
    private BigDecimal discountValue;

    @Column(name = "DiscountUnit", nullable = false)
    @Enumerated(EnumType.STRING)
    private DiscountUnit unit;

    @OneToMany(mappedBy = "discounts",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    private List<DiscountDetail> discountDetails;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private User user;

}
