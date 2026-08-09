package com.example.duanqlpt.entity;

// Ba vai tro trong he thong:
// ADMIN : toan quyen (them / sua / xoa phong, nguoi thue, hop dong; quan ly nhan su ...)
// STAFF : nhan vien duoc phan cong quan ly MOT day tro cu the (vd: day A).
//         Duoc xem du lieu trong day minh quan ly, cap nhat trang thai phong,
//         xac nhan da thu tien, tiep nhan & xu ly yeu cau bao tri.
//         KHONG duoc them / xoa phong, nguoi thue, hop dong.
// TENANT: tai khoan cua nguoi thue phong (tu quan). Chi duoc xem thong tin
//         phong / hop dong / hoa don CUA CHINH MINH va gui yeu cau bao tri.
public enum Role {
    ADMIN,
    STAFF,
    TENANT
}
