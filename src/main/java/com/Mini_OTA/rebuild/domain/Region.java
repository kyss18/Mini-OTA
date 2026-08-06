package com.Mini_OTA.rebuild.domain;

import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Data
@Table(name="regions")
@Entity
public class Region {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;

    @OneToMany(mappedBy = "region")
    private List<Province> provinces;

}
