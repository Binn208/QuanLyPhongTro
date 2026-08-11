-- Chay script nay tren SQL Server (database tro_an) truoc khi khoi dong lai ung dung,
-- vi du an dang dat spring.jpa.hibernate.ddl-auto=none nen khong tu tao cot moi.

ALTER TABLE users ADD password_plain_enc NVARCHAR(255) NULL;

-- Tai khoan da tao truoc do (vi du admin/staff/tenant tao thu cong truoc khi co tinh nang nay)
-- se co password_plain_enc = NULL va hien thi dau "—" thay vi mat khau, cho den khi ADMIN
-- doi mat khau cho tai khoan do (qua form Sua) de sinh ban ma hoa moi.
