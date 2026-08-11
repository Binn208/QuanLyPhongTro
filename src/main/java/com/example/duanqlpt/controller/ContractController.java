package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Contract;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.ContractRepository;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/contracts")
public class ContractController {

    private final ContractRepository contractRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    public ContractController(ContractRepository contractRepository, RoomRepository roomRepository, UserRepository userRepository) {
        this.contractRepository = contractRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
    }

    // STAFF (nhan vien quan ly day) chi xem duoc hop dong cua cac phong trong day minh phu trach.
    // Viec gia han / ket thuc hop dong van chi danh cho ADMIN (xem SecurityConfig).
    @GetMapping
    public String list(Model model, Authentication authentication) {
        String staffBlock = managedBlockOf(authentication);
        model.addAttribute("contracts", staffBlock != null
                ? contractRepository.findByRoom_BlockOrderByStartDateDesc(staffBlock)
                : contractRepository.findAll());
        return "contracts";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long roomId,
                          @RequestParam(required = false) String tenantName, Model model) {
        model.addAttribute("rooms", roomRepository.findAll());
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("prefillTenantName", tenantName);
        return "contract-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam Long roomId,
                        @RequestParam String tenantName,
                        @RequestParam String startDate,
                        @RequestParam String endDate) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        Contract contract = new Contract(room, tenantName, LocalDate.parse(startDate),
                LocalDate.parse(endDate), Contract.Status.ACTIVE);
        contractRepository.save(contract);
        return "redirect:/contracts";
    }

    // Gia han hop dong theo so thang nguoi dung chon: 3, 6, 12 hoac 24 thang.
    // Mac dinh 12 thang neu khong truyen (hoac truyen gia tri khong hop le).
    private static final java.util.Set<Integer> ALLOWED_RENEW_MONTHS = java.util.Set.of(3, 6, 12, 24);

    @PostMapping("/{id}/renew")
    public String renew(@PathVariable Long id, @RequestParam(defaultValue = "12") Integer months) {
        Contract c = contractRepository.findById(id).orElseThrow();
        int safeMonths = ALLOWED_RENEW_MONTHS.contains(months) ? months : 12;
        c.setEndDate(c.getEndDate().plusMonths(safeMonths));
        c.setStatus(Contract.Status.ACTIVE);
        contractRepository.save(c);
        return "redirect:/contracts";
    }

    @PostMapping("/{id}/end")
    public String end(@PathVariable Long id) {
        Contract c = contractRepository.findById(id).orElseThrow();
        c.setStatus(Contract.Status.ENDED);
        contractRepository.save(c);

        Room room = c.getRoom();
        room.setStatus(Room.Status.TRONG);
        roomRepository.save(room);

        return "redirect:/contracts";
    }

    private String managedBlockOf(Authentication authentication) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (!isStaff) return null;
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        return user != null ? user.getManagedBlock() : null;
    }
}
