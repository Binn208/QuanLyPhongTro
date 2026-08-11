/* =====================================================================
   DuAnQLPT - QUẢN LÝ PHÒNG TRỌ
   Script tạo cơ sở dữ liệu cho SQL Server, dựa theo các entity JPA:
   Room, Tenant, User, Contract, Bill, MaintenanceRequest
   (application.properties: spring.jpa.hibernate.ddl-auto=none
    => project không tự tạo bảng, phải chạy script này trước khi start app)
   ===================================================================== */

IF DB_ID('tro_an') IS NULL
BEGIN
    CREATE DATABASE tro_an;
END
GO

USE tro_an;
GO

/* ---------------------------------------------------------------------
   1. ROOMS - Phòng trọ
   --------------------------------------------------------------------- */
IF OBJECT_ID('dbo.rooms', 'U') IS NOT NULL DROP TABLE dbo.rooms;
GO
CREATE TABLE dbo.rooms (
                           id          BIGINT IDENTITY(1,1) PRIMARY KEY,
                           room_no     NVARCHAR(10)  NOT NULL,          -- vd: A101
                           block       NVARCHAR(5)   NOT NULL,           -- dãy: A, B, C, D
                           area        INT           NULL,               -- diện tích m2
                           price       BIGINT        NULL,               -- giá thuê / tháng
                           status      NVARCHAR(20)  NOT NULL DEFAULT 'TRONG',  -- TRONG | DA_THUE
                           CONSTRAINT UQ_rooms_room_no UNIQUE (room_no),
                           CONSTRAINT CK_rooms_status CHECK (status IN ('TRONG', 'DA_THUE'))
);
GO

/* ---------------------------------------------------------------------
   2. TENANTS - Người thuê
   --------------------------------------------------------------------- */
IF OBJECT_ID('dbo.tenants', 'U') IS NOT NULL DROP TABLE dbo.tenants;
GO
CREATE TABLE dbo.tenants (
                             id              BIGINT IDENTITY(1,1) PRIMARY KEY,
                             full_name       NVARCHAR(255) NOT NULL,
                             phone           NVARCHAR(50)  NULL,
                             cccd            NVARCHAR(50)  NULL,
                             move_in_date    DATE          NULL,
                             room_id         BIGINT        NULL,
                             CONSTRAINT FK_tenants_room FOREIGN KEY (room_id)
                                 REFERENCES dbo.rooms(id)
);
GO

/* ---------------------------------------------------------------------
   3. USERS - Tài khoản đăng nhập (ADMIN / STAFF / TENANT)
   --------------------------------------------------------------------- */
IF OBJECT_ID('dbo.users', 'U') IS NOT NULL DROP TABLE dbo.users;
GO
CREATE TABLE dbo.users (
                           id              BIGINT IDENTITY(1,1) PRIMARY KEY,
                           username        NVARCHAR(50)  NOT NULL,
                           password        NVARCHAR(255) NOT NULL,       -- mật khẩu đã mã hóa BCrypt
                           full_name       NVARCHAR(255) NULL,
                           role            NVARCHAR(20)  NOT NULL DEFAULT 'TENANT',  -- ADMIN | STAFF | TENANT
                           enabled         BIT           NOT NULL DEFAULT 1,
                           managed_block   NVARCHAR(5)   NULL,            -- chỉ dùng cho STAFF
                           phone           NVARCHAR(20)  NULL,
                           tenant_id       BIGINT        NULL,             -- chỉ dùng cho TENANT (1-1 với tenants)
                           CONSTRAINT UQ_users_username UNIQUE (username),
                           CONSTRAINT UQ_users_tenant_id UNIQUE (tenant_id),
                           CONSTRAINT CK_users_role CHECK (role IN ('ADMIN', 'STAFF', 'TENANT')),
                           CONSTRAINT FK_users_tenant FOREIGN KEY (tenant_id)
                               REFERENCES dbo.tenants(id)
);
GO

/* ---------------------------------------------------------------------
   4. CONTRACTS - Hợp đồng thuê
   --------------------------------------------------------------------- */
IF OBJECT_ID('dbo.contracts', 'U') IS NOT NULL DROP TABLE dbo.contracts;
GO
CREATE TABLE dbo.contracts (
                               id              BIGINT IDENTITY(1,1) PRIMARY KEY,
                               room_id         BIGINT        NOT NULL,
                               tenant_name     NVARCHAR(255) NULL,
                               start_date      DATE          NULL,
                               end_date        DATE          NULL,
                               status          NVARCHAR(20)  NOT NULL DEFAULT 'ACTIVE', -- ACTIVE | EXPIRING | ENDED
                               CONSTRAINT CK_contracts_status CHECK (status IN ('ACTIVE', 'EXPIRING', 'ENDED')),
                               CONSTRAINT FK_contracts_room FOREIGN KEY (room_id)
                                   REFERENCES dbo.rooms(id)
);
GO

/* ---------------------------------------------------------------------
   5. BILLS - Hóa đơn
   --------------------------------------------------------------------- */
IF OBJECT_ID('dbo.bills', 'U') IS NOT NULL DROP TABLE dbo.bills;
GO
CREATE TABLE dbo.bills (
                           id                    BIGINT IDENTITY(1,1) PRIMARY KEY,
                           room_id               BIGINT        NOT NULL,
                           period                NVARCHAR(10)  NULL,            -- vd: 07/2026 (field java: month)
                           amount                BIGINT        NULL,            -- tổng tiền phải thu
                           due_date              DATE          NULL,
                           status                NVARCHAR(20)  NOT NULL DEFAULT 'OVERDUE',
    -- PAID | OVERDUE | PENDING_CONFIRM | UNPAID
                           rent_amount           BIGINT        NULL,
                           electric_amount       BIGINT        NULL,
                           water_amount          BIGINT        NULL,
                           service_amount        BIGINT        NULL,
                           transfer_proof_path   NVARCHAR(255) NULL,            -- ảnh chứng từ chuyển khoản
                           CONSTRAINT CK_bills_status CHECK (status IN ('PAID', 'OVERDUE', 'PENDING_CONFIRM', 'UNPAID')),
                           CONSTRAINT FK_bills_room FOREIGN KEY (room_id)
                               REFERENCES dbo.rooms(id)
);
GO

/* ---------------------------------------------------------------------
   6. MAINTENANCE_REQUESTS - Yêu cầu bảo trì / sửa chữa
   --------------------------------------------------------------------- */
IF OBJECT_ID('dbo.maintenance_requests', 'U') IS NOT NULL DROP TABLE dbo.maintenance_requests;
GO
CREATE TABLE dbo.maintenance_requests (
                                          id                  BIGINT IDENTITY(1,1) PRIMARY KEY,
                                          room_id             BIGINT        NOT NULL,
                                          tenant_id           BIGINT        NULL,
                                          description         NVARCHAR(500) NOT NULL,
                                          created_date        DATE          NOT NULL DEFAULT CAST(GETDATE() AS DATE),
                                          status              NVARCHAR(20)  NOT NULL DEFAULT 'PENDING', -- PENDING | IN_PROGRESS | DONE
                                          staff_note          NVARCHAR(500) NULL,
                                          photo_path          NVARCHAR(255) NULL,   -- ảnh do người thuê gửi kèm
                                          after_photo_path    NVARCHAR(255) NULL,   -- ảnh sau khi xử lý (do admin/staff up)
                                          CONSTRAINT CK_maintenance_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'DONE')),
                                          CONSTRAINT FK_maintenance_room FOREIGN KEY (room_id)
                                              REFERENCES dbo.rooms(id),
                                          CONSTRAINT FK_maintenance_tenant FOREIGN KEY (tenant_id)
                                              REFERENCES dbo.tenants(id)
);
GO

/* ---------------------------------------------------------------------
   INDEX phụ trợ cho các truy vấn hay dùng (theo room, theo status...)
   --------------------------------------------------------------------- */
CREATE INDEX IX_tenants_room_id            ON dbo.tenants(room_id);
CREATE INDEX IX_contracts_room_id          ON dbo.contracts(room_id);
CREATE INDEX IX_bills_room_id              ON dbo.bills(room_id);
CREATE INDEX IX_bills_status               ON dbo.bills(status);
CREATE INDEX IX_maintenance_room_id        ON dbo.maintenance_requests(room_id);
CREATE INDEX IX_maintenance_tenant_id      ON dbo.maintenance_requests(tenant_id);
CREATE INDEX IX_maintenance_status         ON dbo.maintenance_requests(status);
GO

/* =====================================================================
   GHI CHÚ:
   - Bảng users: tài khoản admin/staff/tenant được ứng dụng TỰ TẠO khi
     chạy lần đầu (xem DataInitializer.java) với mật khẩu mã hóa BCrypt
     (admin/admin123, staff_a..d/staff123, tenant1-2/tenant123), nên
     KHÔNG cần insert thủ công user ở đây.
   - Dữ liệu mẫu phòng/người thuê/hợp đồng/hóa đơn cũng được
     DataInitializer tự nạp nếu bảng rooms đang rỗng khi app khởi động.
   - Nếu bạn muốn tự insert dữ liệu mẫu bằng SQL thay vì để app tự nạp,
     có thể yêu cầu mình viết thêm phần INSERT tương ứng.
   ===================================================================== */

ALTER TABLE users ADD password_plain_enc NVARCHAR(255) NULL;