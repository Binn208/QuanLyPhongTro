package com.example.duanqlpt.repository;


import com.example.duanqlpt.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
}
