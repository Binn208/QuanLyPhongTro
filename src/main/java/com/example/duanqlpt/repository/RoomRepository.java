package com.example.duanqlpt.repository;


import com.example.duanqlpt.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByRoomNo(String roomNo);
    boolean existsByRoomNo(String roomNo);
    List<Room> findByBlockOrderByRoomNo(String block);

    // Danh sach phong con trong, dung de loc lua chon phong trong man "Them nguoi thue"
    List<Room> findByStatusOrderByRoomNo(Room.Status status);

    List<Room> findAllByOrderByRoomNo();
}
