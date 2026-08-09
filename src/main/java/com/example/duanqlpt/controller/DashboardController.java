package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Bill;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final RoomRepository roomRepository;
    private final BillRepository billRepository;
    private final UserRepository userRepository;

    public DashboardController(RoomRepository roomRepository, BillRepository billRepository, UserRepository userRepository) {
        this.roomRepository = roomRepository;
        this.billRepository = billRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/")
    public String dashboard(Model model, Authentication authentication) {
        // Nguoi thue (TENANT) khong co trang tong quan quan ly -> dua ve khu vuc tu quan cua ho
        boolean isTenant = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_TENANT"));
        if (isTenant) {
            return "redirect:/my-room";
        }

        // STAFF (nhan vien quan ly day) chi xem so lieu cua day minh phu trach
        billRepository.promoteOverdueBills(); // tu dong chuyen hoa don da qua han tu UNPAID -> OVERDUE
        String staffBlock;
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (isStaff) {
            User user = userRepository.findByUsername(authentication.getName()).orElse(null);
            staffBlock = user != null ? user.getManagedBlock() : null;
        } else {
            staffBlock = null;
        }

        List<Room> rooms = staffBlock != null ? roomRepository.findByBlockOrderByRoomNo(staffBlock) : roomRepository.findAll();
        List<Bill> overdueBillsAll = billRepository.findByStatus(Bill.Status.OVERDUE);
        List<Bill> overdueBills = staffBlock != null
                ? overdueBillsAll.stream().filter(b -> b.getRoom().getBlock().equals(staffBlock)).toList()
                : overdueBillsAll;

        long total = rooms.size();
        long occupied = rooms.stream().filter(r -> r.getStatus() == Room.Status.DA_THUE).count();
        long vacant = total - occupied;

        List<Bill> allBillsScope = staffBlock != null
                ? billRepository.findByRoom_BlockOrderByDueDateDesc(staffBlock)
                : billRepository.findAll();
        long revenueExpected = allBillsScope.stream().mapToLong(Bill::getAmount).sum();
        long revenueOverdue = overdueBills.stream().mapToLong(Bill::getAmount).sum();
        long revenueCollected = revenueExpected - revenueOverdue;

        // Chuan bi du lieu cho bang chia khoa: moi phong biet trang thai CSS va ten nguoi thue
        List<Map<String, Object>> rack = new ArrayList<>();
        for (Room r : rooms) {
            Map<String, Object> item = new HashMap<>();
            String cssClass;
            String tenantName = "Còn trống";
            if (r.getStatus() == Room.Status.TRONG) {
                cssClass = "trong";
            } else {
                boolean isOverdue = overdueBillsAll.stream().anyMatch(b -> b.getRoom().getId().equals(r.getId()));
                cssClass = isOverdue ? "qhan" : "thue";
                tenantName = (r.getTenants() != null && !r.getTenants().isEmpty())
                        ? r.getTenants().get(0).getFullName() : "—";
            }
            item.put("id", r.getId());
            item.put("roomNo", r.getRoomNo());
            item.put("cssClass", cssClass);
            item.put("tenantName", tenantName);
            rack.add(item);
        }

        // Tinh so ngay qua han cho tung hoa don qua han
        List<Map<String, Object>> overdueView = new ArrayList<>();
        for (Bill b : overdueBills) {
            Map<String, Object> item = new HashMap<>();
            item.put("roomNo", b.getRoom().getRoomNo());
            item.put("tenantName", b.getRoom().getTenants() != null && !b.getRoom().getTenants().isEmpty()
                    ? b.getRoom().getTenants().get(0).getFullName() : "—");
            item.put("amount", b.getAmount());
            item.put("daysLate", ChronoUnit.DAYS.between(b.getDueDate(), LocalDate.now()));
            overdueView.add(item);
        }

        model.addAttribute("rack", rack);
        model.addAttribute("overdueView", overdueView);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("totalRooms", total);
        model.addAttribute("occupiedRooms", occupied);
        model.addAttribute("vacantRooms", vacant);
        model.addAttribute("occupiedPercent", total == 0 ? 0 : Math.round(occupied * 100.0 / total));
        model.addAttribute("revenueExpected", revenueExpected);
        model.addAttribute("revenueCollected", revenueCollected);
        model.addAttribute("revenueOverdue", revenueOverdue);
        model.addAttribute("staffBlock", staffBlock);

        return "dashboard";
    }
}
