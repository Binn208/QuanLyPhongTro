package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.ContractRepository;
import com.example.duanqlpt.repository.MaintenanceRequestRepository;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final ContractRepository contractRepository;
    private final BillRepository billRepository;
    private final MaintenanceRequestRepository maintenanceRequestRepository;

    public RoomController(RoomRepository roomRepository, UserRepository userRepository,
                           ContractRepository contractRepository, BillRepository billRepository,
                           MaintenanceRequestRepository maintenanceRequestRepository) {
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.contractRepository = contractRepository;
        this.billRepository = billRepository;
        this.maintenanceRequestRepository = maintenanceRequestRepository;
    }

    // Danh sach phong, co the loc theo trang thai: /rooms?status=DA_THUE
    // STAFF (nhan vien quan ly day) chi thay duoc phong trong day minh phu trach
    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model, Authentication authentication) {
        String staffBlock = managedBlockOf(authentication);

        var rooms = (staffBlock != null ? roomRepository.findByBlockOrderByRoomNo(staffBlock) : roomRepository.findAll())
                .stream()
                .filter(r -> status == null || status.isBlank() || r.getStatus().name().equals(status))
                .toList();

        model.addAttribute("rooms", rooms);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("staffBlock", staffBlock);
        return "rooms";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("room", new Room());
        return "room-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay phong id=" + id));
        model.addAttribute("room", room);
        return "room-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute Room room) {
        roomRepository.save(room);
        return "redirect:/rooms";
    }

    // STAFF chi duoc doi trang thai phong (trong / da thue) trong pham vi day minh quan ly,
    // khong duoc them / xoa / sua cac thong tin khac cua phong
    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id, @RequestParam Room.Status status, Authentication authentication) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay phong id=" + id));

        String staffBlock = managedBlockOf(authentication);
        if (staffBlock != null && !staffBlock.equals(room.getBlock())) {
            throw new AccessDeniedException(
                    "Bạn không có quyền quản lý phòng thuộc dãy " + room.getBlock());
        }

        room.setStatus(status);
        roomRepository.save(room);
        return "redirect:/rooms";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        Room room = roomRepository.findById(id).orElse(null);
        if (room != null && room.getTenants() != null) {
            // Xoa phong se cascade xoa nguoi thue trong phong; neu nguoi thue nao dang co
            // tai khoan dang nhap (bang users tro toi qua tenant_id) thi phai chan lai,
            // neu khong se vi pham khoa ngoai FK_users_tenant.
            boolean hasTenantWithAccount = room.getTenants().stream()
                    .anyMatch(t -> userRepository.findByTenant_Id(t.getId()).isPresent());
            if (hasTenantWithAccount) {
                redirectAttributes.addFlashAttribute("error",
                        "Không thể xóa phòng: có người thuê trong phòng đang có tài khoản đăng nhập. Vui lòng xóa tài khoản đó trước.");
                return "redirect:/rooms";
            }
        }
        roomRepository.deleteById(id);
        return "redirect:/rooms";
    }

    // Tra ve mot manh HTML (khong co sidebar/layout) de nhung vao modal "Chi tiet phong"
    // duoc goi bang fetch() tu bang phong o trang Tong quan / danh sach Phong tro.
    @GetMapping("/{id}/detail")
    public String detail(@PathVariable Long id, Model model, Authentication authentication) {
        billRepository.promoteOverdueBills(); // tu dong chuyen hoa don da qua han tu UNPAID -> OVERDUE
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay phong id=" + id));

        String staffBlock = managedBlockOf(authentication);
        if (staffBlock != null && !staffBlock.equals(room.getBlock())) {
            throw new AccessDeniedException("Bạn không có quyền xem phòng thuộc dãy " + room.getBlock());
        }

        model.addAttribute("room", room);
        model.addAttribute("tenants", room.getTenants() != null ? room.getTenants() : java.util.List.of());
        model.addAttribute("contracts", contractRepository.findByRoomOrderByStartDateDesc(room));
        model.addAttribute("bills", billRepository.findByRoomOrderByDueDateDesc(room));
        model.addAttribute("requests", maintenanceRequestRepository.findByRoomOrderByCreatedDateDesc(room));
        return "room-detail";
    }

    // Tra ve day (block) STAFF dang phu trach, hoac null neu la ADMIN (khong bi gioi han)
    private String managedBlockOf(Authentication authentication) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (!isStaff) return null;
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        return user != null ? user.getManagedBlock() : null;
    }
}
