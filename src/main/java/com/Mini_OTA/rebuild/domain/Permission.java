package com.Mini_OTA.rebuild.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


import java.util.HashSet;
import java.util.Set;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "Permissions")
@Getter
@Setter
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PermissionID")
    private Long id;

    @Column(name = "PermissionName", nullable = false, unique = true)
    private String permissionName;

    @Column(name = "ApiPath", nullable = false)
    private String apiPath;

    @Column(name = "Method", nullable = false, length = 10)
    private String method;

    @Column(name = "Module", nullable = false)
    private String module;

    @ManyToMany(mappedBy = "permissions")
    @JsonIgnore
    private Set<Role> roles = new HashSet<>();
}
