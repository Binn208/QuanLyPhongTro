package com.example.duanqlpt.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bills")
public class Bill {

    // UNPAID: hoa don da tao nhung chua toi han thanh toan (chua qua han, chua thu)
    // PENDING_CONFIRM: nguoi thue da bam "toi da chuyen khoan", cho nhan vien/admin xac nhan
    public enum Status { PAID, OVERDUE, PENDING_CONFIRM, UNPAID }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "period", length = 10)
    private String month;      // vi du: 07/2026

    private Long amount;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    private Status status = Status.OVERDUE;

    // Chi tiet cac khoan trong hoa don (tuy chon - co the null neu hoa don cu chua co du lieu nay).
    // amount o tren van la TONG tien phai thu, dung cho moi tinh toan/thong ke hien co.
    @Column(name = "rent_amount")
    private Long rentAmount;

    @Column(name = "electric_amount")
    private Long electricAmount;

    @Column(name = "water_amount")
    private Long waterAmount;

    @Column(name = "service_amount")
    private Long serviceAmount;

    // Duong dan (vi du: /uploads/bills/xxx.jpg) toi anh bill/chung tu chuyen khoan do nguoi thue
    // tai len khi bam "Toi da chuyen khoan". Co the null neu nguoi thue khong dinh kem anh.
    @Column(name = "transfer_proof_path", length = 255)
    private String transferProofPath;

    // Thoi diem nguoi thue bam "Toi da chuyen khoan" (ngay/gio bao thanh toan), de ben admin
    // biet chinh xac ngay chuyen khoan khi xac nhan/doi chieu. Null neu chua bao gio bao thanh toan.
    @Column(name = "transfer_submitted_at")
    private LocalDateTime transferSubmittedAt;

    public Bill() {}

    public Bill(Room room, String month, Long amount, LocalDate dueDate, Status status) {
        this.room = room;
        this.month = month;
        this.amount = amount;
        this.dueDate = dueDate;
        this.status = status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public Long getAmount() { return amount; }
    public void setAmount(Long amount) { this.amount = amount; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public Long getRentAmount() { return rentAmount; }
    public void setRentAmount(Long rentAmount) { this.rentAmount = rentAmount; }

    public Long getElectricAmount() { return electricAmount; }
    public void setElectricAmount(Long electricAmount) { this.electricAmount = electricAmount; }

    public Long getWaterAmount() { return waterAmount; }
    public void setWaterAmount(Long waterAmount) { this.waterAmount = waterAmount; }

    public Long getServiceAmount() { return serviceAmount; }
    public void setServiceAmount(Long serviceAmount) { this.serviceAmount = serviceAmount; }

    public String getTransferProofPath() { return transferProofPath; }
    public void setTransferProofPath(String transferProofPath) { this.transferProofPath = transferProofPath; }

    public LocalDateTime getTransferSubmittedAt() { return transferSubmittedAt; }
    public void setTransferSubmittedAt(LocalDateTime transferSubmittedAt) { this.transferSubmittedAt = transferSubmittedAt; }

    // Co du lieu chi tiet dien/nuoc/dich vu hay khong (de giao dien quyet dinh hien thi bang chi tiet hay chi tong tien)
    public boolean hasBreakdown() {
        return rentAmount != null || electricAmount != null || waterAmount != null || serviceAmount != null;
    }
}
