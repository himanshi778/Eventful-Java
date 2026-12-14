package com.addonshareware.eventful.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity @Table(name="events")
public class Event {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) public Organization organization;
    @Column(nullable=false) public String name;
    @Column(nullable=false, unique=true) public String slug;
    @Lob public String description;
    public String category;
    public LocalDate eventDate;
    public LocalTime startTime;
    public LocalTime endTime;
    public String venue;
    public String mode = "offline";
    public String organizer;
    public String contact;
    public String banner;
    public String logo;
    public boolean published;
    public boolean closed;
    public LocalDate registrationStart;
    public LocalDate registrationEnd;
    public String theme = "#5948d6";
    @Lob public String sectionsJson = "[]";
    @Lob public String fieldsJson = "[]";
    public Event() {}
}
