package com.example.duanqlpt.entity;

import jakarta.persistence.*;

// Cau hinh thanh toan CHUNG cho toan bo nha tro (mot ban ghi duy nhat, id = 1).
// ADMIN cau hinh anh QR chuyen khoan + thong tin ngan hang tai trang /payment-settings,
// nguoi thue se thay anh QR nay khi thanh toan hoa don (xem bill-detail.html).
@Entity
@Table(name = "payment_settings")
public class PaymentSetting {

    @Id
    private Long id = 1L;

    // Duong dan (vi du: /uploads/qr/xxx.jpg) toi anh QR chuyen khoan do ADMIN tai len.
    @Column(name = "qr_image_path", length = 255)
    private String qrImagePath;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "account_number", length = 50)
    private String accountNumber;

    @Column(name = "account_holder", length = 100)
    private String accountHolder;

    @Column(name = "note", length = 255)
    private String note;

    public PaymentSetting() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getQrImagePath() { return qrImagePath; }
    public void setQrImagePath(String qrImagePath) { this.qrImagePath = qrImagePath; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public String getAccountHolder() { return accountHolder; }
    public void setAccountHolder(String accountHolder) { this.accountHolder = accountHolder; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    // Co du lieu de hien thi cho nguoi thue hay chua (co anh QR hoac co thong tin ngan hang)
    public boolean hasAnyInfo() {
        return qrImagePath != null || bankName != null || accountNumber != null || accountHolder != null;
    }
}
