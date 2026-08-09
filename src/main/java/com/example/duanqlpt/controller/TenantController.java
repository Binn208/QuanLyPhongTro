package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.Tenant;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.TenantRepository;
import com.example.duanqlpt.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tenants")
public class TenantController {

    private final TenantRepository tenantRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    public TenantController(TenantRepository tenantRepository, RoomRepository roomRepository, UserRepository userRepository) {
        this.tenantRepository = tenantRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
    }

    // STAFF (nhan vien quan ly day) chi thay nguoi thue thuoc cac phong trong day minh phu trach
    @GetMapping
    public String list(Model model, Authentication authentication) {
        String staffBlock = managedBlockOf(authentication);
        model.addAttribute("tenants", staffBlock != null
                ? tenantRepository.findByRoom_BlockOrderByFullName(staffBlock)
                : tenantRepository.findAll());
        return "tenants";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("tenant", new Tenant());
        model.addAttribute("rooms", roomRepository.findAll());
        return "tenant-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay nguoi thue id=" + id));
        model.addAttribute("tenant", tenant);
        model.addAttribute("rooms", roomRepository.findAll());
        return "tenant-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long id,
                        @RequestParam String fullName,
                        @RequestParam String phone,
                        @RequestParam String cccd,
                        @RequestParam String moveInDate,
                        @RequestParam Long roomId) {
        Tenant tenant = (id != null) ? tenantRepository.findById(id).orElse(new Tenant()) : new Tenant();
        Room room = roomRepository.findById(roomId).orElseThrow();

        tenant.setFullName(fullName);
        tenant.setPhone(phone);
        tenant.setCccd(cccd);
        tenant.setMoveInDate(java.time.LocalDate.parse(moveInDate));
        tenant.setRoom(room);
        tenantRepository.save(tenant);

        // Phong da co nguoi thue thi chuyen trang thai
        room.setStatus(Room.Status.DA_THUE);
        roomRepository.save(room);

        return "redirect:/tenants";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        // Neu nguoi thue nay dang co tai khoan dang nhap (bang users tro toi qua tenant_id)
        // thi khong the xoa truc tiep, vi se vi pham khoa ngoai FK_users_tenant.
        if (userRepository.findByTenant_Id(id).isPresent()) {
            redirectAttributes.addFlashAttribute("error",
                    "Không thể xóa: người thuê này đang có tài khoản đăng nhập.");
            return "redirect:/tenants";
        }
        tenantRepository.deleteById(id);
        return "redirect:/tenants";
    }

    private String managedBlockOf(Authentication authentication) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (!isStaff) return null;
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        return user != null ? user.getManagedBlock() : null;
    }
}
