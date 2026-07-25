package com.example.duanqlpt.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "rooms")
public class Room {

    public enum Status { TRONG, DA_THUE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_no", nullable = false, unique = true, length = 10)
    private String roomNo;      // vi du: A101

    @Column(nullable = false, length = 5)
    private String block;       // day: A, B, C, D

    private Integer area;       // dien tich m2

    private Long price;         // gia thue / thang

    @Enumerated(EnumType.STRING)
    private Status status = Status.TRONG;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tenant> tenants;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Bill> bills;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Contract> contracts;

    public Room() {}

    public Room(String roomNo, String block, Integer area, Long price, Status status) {
        this.roomNo = roomNo;
        this.block = block;
        this.area = area;
        this.price = price;
        this.status = status;
    }

    // Getters & setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomNo() { return roomNo; }
    public void setRoomNo(String roomNo) { this.roomNo = roomNo; }

    public String getBlock() { return block; }
    public void setBlock(String block) { this.block = block; }

    public Integer getArea() { return area; }
    public void setArea(Integer area) { this.area = area; }

    public Long getPrice() { return price; }
    public void setPrice(Long price) { this.price = price; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public List<Tenant> getTenants() { return tenants; }
    public void setTenants(List<Tenant> tenants) { this.tenants = tenants; }

    public List<Bill> getBills() { return bills; }
    public void setBills(List<Bill> bills) { this.bills = bills; }

    public List<Contract> getContracts() { return contracts; }
    public void setContracts(List<Contract> contracts) { this.contracts = contracts; }
}
