package com.example.duanqlpt.repository;

import com.example.duanqlpt.entity.MaintenanceRequest;
import com.example.duanqlpt.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceRequestRepository extends JpaRepository<MaintenanceRequest, Long> {
    List<MaintenanceRequest> findByRoom_BlockOrderByCreatedDateDesc(String block);
    List<MaintenanceRequest> findByTenant_IdOrderByCreatedDateDesc(Long tenantId);
    List<MaintenanceRequest> findAllByOrderByCreatedDateDesc();
    List<MaintenanceRequest> findByRoomOrderByCreatedDateDesc(Room room);
}
