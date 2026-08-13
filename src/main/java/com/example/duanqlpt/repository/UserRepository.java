package com.example.duanqlpt.repository;

import com.example.duanqlpt.entity.Role;
import com.example.duanqlpt.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    // Tim nhan vien (STAFF) dang phu trach mot day tro cu the, de hien thi thong tin lien he cho nguoi thue
    Optional<User> findFirstByRoleAndManagedBlock(Role role, String managedBlock);

    // Danh sach tai khoan theo vai tro, dung cho man ADMIN quan ly tai khoan nguoi thue (TENANT)
    List<User> findByRoleOrderByFullName(Role role);

    // Tim tai khoan (neu co) da duoc gan cho mot ho so nguoi thue cu the
    Optional<User> findByTenant_Id(Long tenantId);

    // Tim tai khoan mac dinh gan voi mot phong cu the (moi phong 1 tai khoan)
    Optional<User> findByRoom_Id(Long roomId);
}
