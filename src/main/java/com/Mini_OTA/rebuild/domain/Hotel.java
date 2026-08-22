package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name="hotels")
public class Hotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String address;
    private String image;
    private String latitude;
    private String longitude;
    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;
    @ManyToOne
    @JoinColumn(name = "province_id")
    private Province province;

    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    private List<Room> rooms;
    @OneToMany(mappedBy = "hotel",fetch = FetchType.LAZY,cascade = CascadeType.REMOVE)
    @JsonIgnore
    List<Review> reviews;
    @PrePersist
    public void prePersist(){
        this.createdBy = JwtUtils.getCurrentUserLogin().orElse("");

        this.createdAt = Instant.now();
    }
    @PreUpdate
    public void updateDate(){
        this.updatedBy = JwtUtils.getCurrentUserLogin().orElse("");
        this.updatedAt=Instant.now();
    }
}
