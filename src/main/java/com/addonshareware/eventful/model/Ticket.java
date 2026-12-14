package com.addonshareware.eventful.model;

import jakarta.persistence.*;

@Entity @Table(name="tickets")
public class Ticket {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) public Event event;
    @Column(nullable=false) public String name;
    @Column(nullable=false) public int quantity;
    public boolean active = true;
    public Ticket() {}
}
