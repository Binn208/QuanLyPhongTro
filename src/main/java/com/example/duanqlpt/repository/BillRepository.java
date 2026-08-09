package com.example.duanqlpt.repository;


import com.example.duanqlpt.entity.Bill;
import com.example.duanqlpt.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

public interface BillRepository extends JpaRepository<Bill, Long> {
    List<Bill> findByStatus(Bill.Status status);
    List<Bill> findByRoom_BlockOrderByDueDateDesc(String block);
    List<Bill> findByRoomOrderByDueDateDesc(Room room);

    // Hoa don moi tao co the dang o trang thai UNPAID (chua toi han). Khi ngay hien tai da vuot qua han
    // thanh toan ma van chua co ai xac nhan da thu, chuyen no sang OVERDUE. Goi ham nay o dau cac trang
    // hien thi hoa don/tong quan de trang thai luon dung, khong can chay job rieng.
    @Modifying
    @Transactional
    @Query("update Bill b set b.status = :overdue where b.status = :unpaid and b.dueDate < :today")
    int promoteOverdueBills(@Param("overdue") Bill.Status overdue, @Param("unpaid") Bill.Status unpaid, @Param("today") LocalDate today);

    default void promoteOverdueBills() {
        promoteOverdueBills(Bill.Status.OVERDUE, Bill.Status.UNPAID, LocalDate.now());
    }
}
