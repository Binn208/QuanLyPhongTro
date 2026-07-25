package com.example.duanqlpt.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "tenants")
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    private String phone;

    private String cccd;

    @Column(name = "move_in_date")
    private LocalDate moveInDate;

    @ManyToOne
    @JoinColumn(name = "room_id")
    private Room room;

    public Tenant() {}

    public Tenant(String fullName, String phone, String cccd, LocalDate moveInDate, Room room) {
        this.fullName = fullName;
        this.phone = phone;
        this.cccd = cccd;
        this.moveInDate = moveInDate;
        this.room = room;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCccd() { return cccd; }
    public void setCccd(String cccd) { this.cccd = cccd; }

    public LocalDate getMoveInDate() { return moveInDate; }
    public void setMoveInDate(LocalDate moveInDate) { this.moveInDate = moveInDate; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }
}
