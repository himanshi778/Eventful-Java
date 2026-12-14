package com.addonshareware.eventful.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="registrations", indexes=@Index(name="idx_registration_event", columnList="event_id"))
public class Registration {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) public Event event;
    @ManyToOne(fetch=FetchType.LAZY) public Ticket ticket;
    @Column(nullable=false, unique=true) public String code;
    @Lob @Column(nullable=false) public String valuesJson;
    @Column(nullable=false) public String attendeeName;
    @Column(nullable=false) public String attendeeEmail;
    public String attendeePhone;
    public LocalDateTime createdAt = LocalDateTime.now();
    public Registration() {}
}
