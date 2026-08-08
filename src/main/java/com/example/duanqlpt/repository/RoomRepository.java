package com.example.duanqlpt.repository;


import com.example.duanqlpt.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByRoomNo(String roomNo);
    boolean existsByRoomNo(String roomNo);
    List<Room> findByBlockOrderByRoomNo(String block);
}
