package com.example.duanqlpt.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

// Yeu cau bao tri / sua chua do nguoi thue gui len, nhan vien quan ly day xu ly.
@Entity
@Table(name = "maintenance_requests")
public class MaintenanceRequest {

    public enum Status { PENDING, IN_PROGRESS, DONE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "created_date", nullable = false)
    private LocalDate createdDate = LocalDate.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    // Ghi chu / phan hoi cua nhan vien khi xu ly yeu cau
    @Column(name = "staff_note", length = 500)
    private String staffNote;

    // Duong dan (tuong doi, vi du: /uploads/maintenance/xxx.jpg) toi anh minh hoa su co do nguoi thue dinh kem.
    // Co the null neu nguoi thue khong gui anh.
    @Column(name = "photo_path", length = 255)
    private String photoPath;

    // Duong dan toi anh do ADMIN/STAFF chup/tai len SAU KHI da xu ly xong yeu cau, de nguoi thue
    // xem lai ket qua sua chua. Co the null neu chua co anh sau khi sua.
    @Column(name = "after_photo_path", length = 255)
    private String afterPhotoPath;

    public MaintenanceRequest() {}

    public MaintenanceRequest(Room room, Tenant tenant, String description) {
        this.room = room;
        this.tenant = tenant;
        this.description = description;
        this.createdDate = LocalDate.now();
        this.status = Status.PENDING;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getStaffNote() { return staffNote; }
    public void setStaffNote(String staffNote) { this.staffNote = staffNote; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public String getAfterPhotoPath() { return afterPhotoPath; }
    public void setAfterPhotoPath(String afterPhotoPath) { this.afterPhotoPath = afterPhotoPath; }
}
