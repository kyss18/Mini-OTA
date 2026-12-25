package com.Mini_OTA.rebuild.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name="provinces")
public class Province {
    @Id
    private String id;
    private String name;
    @OneToMany(mappedBy = "province",fetch = FetchType.LAZY)
    @JsonIgnore
    private Set<Ward> wards;
}
