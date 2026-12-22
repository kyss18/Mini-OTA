package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.audit.BaseAuditEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

// @Getter/@Setter thay @Data: View nằm trong Set<View> của Room, hashCode của
// @Data sẽ đi vòng qua rooms.
@Entity
@Table(name="views")
@Getter
@Setter
public class View extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String name;
    @Column(nullable = false)
    private String icon;

    @ManyToMany(mappedBy = "views")
    @JsonIgnore
    private Set<Room> rooms = new HashSet<>();
}
