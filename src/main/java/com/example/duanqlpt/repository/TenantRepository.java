package com.example.duanqlpt.repository;


import com.example.duanqlpt.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    List<Tenant> findByRoom_BlockOrderByFullName(String block);
}
