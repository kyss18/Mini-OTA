package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.domain.audit.BaseAuditEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "Roles")
@Getter
@Setter
public class Role extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RoleID")
    private Long id;

    @Column(name = "RoleName", nullable = false, unique = true)
    private String roleName;

    @Column(name = "Description")
    private String description;

    @Column(name = "Active", nullable = false)
    private Boolean active = true;

    @Column(name = "IsDefault", nullable = false)
    private Boolean isDefault = false;

    @Column(name = "Level", nullable = false)
    private Integer level;

    @ManyToMany
    @JoinTable(
            name = "RolePermissions",
            joinColumns = @JoinColumn(name = "RoleID"),
            inverseJoinColumns = @JoinColumn(name = "PermissionID")
    )
    private Set<Permission> permissions;

    @OneToMany(mappedBy = "roleEntity")
    @JsonIgnore
    private Set<User> users;
}
