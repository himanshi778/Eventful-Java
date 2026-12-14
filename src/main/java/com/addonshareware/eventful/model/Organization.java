package com.addonshareware.eventful.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="organizations")
public class Organization {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public String name;
    @Column(nullable=false, unique=true) public String email;
    @Column(nullable=false) public String phone;
    @Column(nullable=false) public String passwordHash;
    @Lob public String description;
    public String logo;
    public LocalDateTime createdAt = LocalDateTime.now();
    public Organization() {}
}
