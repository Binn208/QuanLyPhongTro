package com.example.duanqlpt.repository;

import com.example.duanqlpt.entity.Contract;
import com.example.duanqlpt.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContractRepository extends JpaRepository<Contract, Long> {
    List<Contract> findByRoom_BlockOrderByStartDateDesc(String block);
    List<Contract> findByRoomOrderByStartDateDesc(Room room);
}
