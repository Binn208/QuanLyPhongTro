package com.example.duanqlpt.repository;


import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    List<Tenant> findByRoom_BlockOrderByFullName(String block);

    // Nhung nguoi thue dang o trong mot phong cu the (dung khi doi phong / xoa nguoi thue
    // de biet phong cu con ai o lai khong)
    List<Tenant> findByRoom(Room room);

    // Tra cuu nhanh nguoi thue theo CCCD hoac SDT, dung cho chuc nang "Tao nhanh hop dong"
    Optional<Tenant> findFirstByCccd(String cccd);
    Optional<Tenant> findFirstByPhone(String phone);
}
