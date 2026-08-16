-- ============================================================
-- QLPT (Quan Ly Phong Tro) - FULL DATABASE SCHEMA (SQL Server)
-- Sinh tu cac entity JPA trong du an: Room, Tenant, User, Contract,
-- Bill, MaintenanceRequest, PaymentSetting.
-- Khop voi application.properties: databaseName=tro_an
-- ============================================================

IF DB_ID('tro_an') IS NULL
BEGIN
    CREATE DATABASE tro_an;
END
GO

USE tro_an;
GO

-- ============================================================
-- 1) rooms
-- ============================================================
IF OBJECT_ID('dbo.rooms', 'U') IS NOT NULL DROP TABLE dbo.rooms;
GO
CREATE TABLE dbo.rooms (
                           id          BIGINT IDENTITY(1,1) PRIMARY KEY,
                           room_no     NVARCHAR(10)  NOT NULL,
                           block       NVARCHAR(5)   NOT NULL,
                           area        INT           NULL,
                           price       BIGINT        NULL,
                           status      NVARCHAR(20)  NOT NULL DEFAULT 'TRONG',
                           CONSTRAINT UQ_rooms_room_no UNIQUE (room_no),
                           CONSTRAINT CK_rooms_status CHECK (status IN ('TRONG', 'DA_THUE'))
);
GO

-- ============================================================
-- 2) tenants (nguoi thue) - FK toi rooms
-- ============================================================
IF OBJECT_ID('dbo.tenants', 'U') IS NOT NULL DROP TABLE dbo.tenants;
GO
CREATE TABLE dbo.tenants (
                             id            BIGINT IDENTITY(1,1) PRIMARY KEY,
                             full_name     NVARCHAR(255) NOT NULL,
                             phone         NVARCHAR(255) NULL,
                             cccd          NVARCHAR(255) NULL,
                             move_in_date  DATE          NULL,
                             room_id       BIGINT        NULL,
                             CONSTRAINT FK_tenants_room FOREIGN KEY (room_id) REFERENCES dbo.rooms(id)
);
GO

-- ============================================================
-- 3) users (tai khoan dang nhap) - FK toi tenants va rooms
-- ============================================================
IF OBJECT_ID('dbo.users', 'U') IS NOT NULL DROP TABLE dbo.users;
GO
CREATE TABLE dbo.users (
                           id             BIGINT IDENTITY(1,1) PRIMARY KEY,
                           username       NVARCHAR(50)  NOT NULL,
                           password       NVARCHAR(255) NOT NULL,
                           full_name      NVARCHAR(255) NULL,
                           role           NVARCHAR(20)  NOT NULL DEFAULT 'TENANT',
                           enabled        BIT           NOT NULL DEFAULT 1,
                           managed_block  NVARCHAR(5)   NULL,
                           phone          NVARCHAR(20)  NULL,
                           tenant_id      BIGINT        NULL,
                           room_id        BIGINT        NULL,
                           CONSTRAINT UQ_users_username UNIQUE (username),
                           CONSTRAINT UQ_users_tenant_id UNIQUE (tenant_id),
                           CONSTRAINT UQ_users_room_id UNIQUE (room_id),
                           CONSTRAINT CK_users_role CHECK (role IN ('ADMIN', 'STAFF', 'TENANT')),
    -- ON DELETE SET NULL: xoa nguoi thue (vd khi xoa phong da co nguoi o) se tu dong go lien ket
    -- tai khoan dang nhap khoi ho so nguoi thue do, thay vi chan xoa boi rang buoc khoa ngoai.
                           CONSTRAINT FK_users_tenant FOREIGN KEY (tenant_id) REFERENCES dbo.tenants(id) ON DELETE SET NULL,
                           CONSTRAINT FK_users_room FOREIGN KEY (room_id) REFERENCES dbo.rooms(id)
);
GO

-- ============================================================
-- 4) contracts (hop dong) - FK toi rooms
-- ============================================================
IF OBJECT_ID('dbo.contracts', 'U') IS NOT NULL DROP TABLE dbo.contracts;
GO
CREATE TABLE dbo.contracts (
                               id           BIGINT IDENTITY(1,1) PRIMARY KEY,
                               room_id      BIGINT        NOT NULL,
                               tenant_name  NVARCHAR(255) NULL,
                               start_date   DATE          NULL,
                               end_date     DATE          NULL,
                               status       NVARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                               CONSTRAINT CK_contracts_status CHECK (status IN ('ACTIVE', 'EXPIRING', 'ENDED')),
                               CONSTRAINT FK_contracts_room FOREIGN KEY (room_id) REFERENCES dbo.rooms(id)
);
GO

-- ============================================================
-- 5) bills (hoa don) - FK toi rooms
-- ============================================================
IF OBJECT_ID('dbo.bills', 'U') IS NOT NULL DROP TABLE dbo.bills;
GO
CREATE TABLE dbo.bills (
                           id                     BIGINT IDENTITY(1,1) PRIMARY KEY,
                           room_id                BIGINT        NOT NULL,
                           period                 NVARCHAR(10)  NULL,   -- vi du: 07/2026
                           amount                 BIGINT        NULL,
                           due_date               DATE          NULL,
                           status                 NVARCHAR(20)  NOT NULL DEFAULT 'OVERDUE',
                           rent_amount            BIGINT        NULL,
                           electric_amount        BIGINT        NULL,
                           water_amount           BIGINT        NULL,
                           service_amount         BIGINT        NULL,
                           transfer_proof_path    NVARCHAR(255) NULL,
                           transfer_submitted_at  DATETIME2     NULL,
                           CONSTRAINT CK_bills_status CHECK (status IN ('PAID', 'OVERDUE', 'PENDING_CONFIRM', 'UNPAID')),
                           CONSTRAINT FK_bills_room FOREIGN KEY (room_id) REFERENCES dbo.rooms(id)
);
GO

-- ============================================================
-- 6) maintenance_requests (yeu cau bao tri) - FK toi rooms, tenants
-- ============================================================
IF OBJECT_ID('dbo.maintenance_requests', 'U') IS NOT NULL DROP TABLE dbo.maintenance_requests;
GO
CREATE TABLE dbo.maintenance_requests (
                                          id                BIGINT IDENTITY(1,1) PRIMARY KEY,
                                          room_id           BIGINT        NOT NULL,
                                          tenant_id         BIGINT        NULL,
                                          description       NVARCHAR(500) NOT NULL,
                                          created_date      DATE          NOT NULL,
                                          status            NVARCHAR(20)  NOT NULL DEFAULT 'PENDING',
                                          staff_note        NVARCHAR(500) NULL,
                                          photo_path        NVARCHAR(255) NULL,
                                          after_photo_path  NVARCHAR(255) NULL,
                                          CONSTRAINT CK_maintenance_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'DONE')),
    -- room_id la NOT NULL: xoa phong se xoa luon cac yeu cau bao tri thuoc phong do (Room.java
    -- khong co @OneToMany mappedBy cho maintenance requests nen JPA khong tu cascade, phai de DB lo).
                                          CONSTRAINT FK_maintenance_room FOREIGN KEY (room_id) REFERENCES dbo.rooms(id) ON DELETE CASCADE,
    -- tenant_id la NULLABLE: xoa nguoi thue chi go lien ket (set NULL), khong xoa yeu cau bao tri.
                                          CONSTRAINT FK_maintenance_tenant FOREIGN KEY (tenant_id) REFERENCES dbo.tenants(id) ON DELETE SET NULL
);
GO

-- ============================================================
-- 7) payment_settings (cau hinh thanh toan chung - 1 dong duy nhat, id = 1)
-- ============================================================
IF OBJECT_ID('dbo.payment_settings', 'U') IS NOT NULL DROP TABLE dbo.payment_settings;
GO
CREATE TABLE dbo.payment_settings (
                                      id              BIGINT PRIMARY KEY,   -- app tu set id = 1, khong IDENTITY
                                      qr_image_path   NVARCHAR(255) NULL,
                                      bank_name       NVARCHAR(100) NULL,
                                      account_number  NVARCHAR(50)  NULL,
                                      account_holder  NVARCHAR(100) NULL,
                                      note            NVARCHAR(255) NULL
);
GO

-- ============================================================
-- Cot du phong: password_plain_enc (mat khau goc ma hoa AES 2 chieu, xem PasswordCipher.java).
-- LUU Y: entity User.java HIEN TAI chua co field anh xa cot nay, nen no CHUA duoc code su dung.
-- Chi giu lai de tuong thich neu ban trien khai tinh nang "admin xem lai mat khau goc" sau nay.
-- ============================================================
ALTER TABLE dbo.users ADD password_plain_enc NVARCHAR(255) NULL;
GO

-- ============================================================
-- INDEX phu tro cho cac truy van hay dung (theo room, theo status...)
-- ============================================================
CREATE INDEX IX_tenants_room_id       ON dbo.tenants(room_id);
CREATE INDEX IX_contracts_room_id     ON dbo.contracts(room_id);
CREATE INDEX IX_bills_room_id         ON dbo.bills(room_id);
CREATE INDEX IX_bills_status          ON dbo.bills(status);
CREATE INDEX IX_maintenance_room_id   ON dbo.maintenance_requests(room_id);
CREATE INDEX IX_maintenance_tenant_id ON dbo.maintenance_requests(tenant_id);
CREATE INDEX IX_maintenance_status    ON dbo.maintenance_requests(status);
GO

-- ============================================================
-- Du lieu mac dinh cho payment_settings (de UI khong loi khi chua cau hinh)
-- ============================================================
IF NOT EXISTS (SELECT 1 FROM dbo.payment_settings WHERE id = 1)
BEGIN
INSERT INTO dbo.payment_settings (id, qr_image_path, bank_name, account_number, account_holder, note)
VALUES (1, NULL, NULL, NULL, NULL, NULL);
END
GO

-- ============================================================
-- LUU Y:
-- - Khong can insert san du lieu rooms/tenants/users/contracts/bills:
--   DataInitializer.java se tu dong sinh du lieu mau (24 phong, 19 nguoi thue,
--   tai khoan admin/staff_a..d, hoa don, hop dong, yeu cau bao tri) trong lan
--   chay dau tien khi bang rooms dang rong.
-- - spring.jpa.hibernate.ddl-auto=none nen Hibernate se KHONG tu tao/sua bang,
--   ban phai chay script nay truoc khi start ung dung.
-- - Tai khoan mac dinh sau khi seed: admin/admin123, staff_a/staff_b/staff_c/staff_d
--   deu dung mat khau staff123. Nen doi ngay sau khi chay thu.
-- ============================================================