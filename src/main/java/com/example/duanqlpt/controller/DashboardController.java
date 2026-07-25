package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Bill;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.RoomRepository;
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

    public DashboardController(RoomRepository roomRepository, BillRepository billRepository) {
        this.roomRepository = roomRepository;
        this.billRepository = billRepository;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        List<Room> rooms = roomRepository.findAll();
        List<Bill> overdueBills = billRepository.findByStatus(Bill.Status.OVERDUE);

        long total = rooms.size();
        long occupied = rooms.stream().filter(r -> r.getStatus() == Room.Status.DA_THUE).count();
        long vacant = total - occupied;

        long revenueExpected = billRepository.findAll().stream().mapToLong(Bill::getAmount).sum();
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
                boolean isOverdue = overdueBills.stream().anyMatch(b -> b.getRoom().getId().equals(r.getId()));
                cssClass = isOverdue ? "qhan" : "thue";
                tenantName = (r.getTenants() != null && !r.getTenants().isEmpty())
                        ? r.getTenants().get(0).getFullName() : "—";
            }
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

        return "dashboard";
    }
}
