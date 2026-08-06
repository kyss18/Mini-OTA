package com.Mini_OTA.rebuild.domain;

import jakarta.persistence.*;
import lombok.Data;

@Data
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

    @ManyToOne
    @JoinColumn(name = "province_id")
    private Province province;
    
}
