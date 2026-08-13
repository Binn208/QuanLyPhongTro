package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.Tenant;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.TenantRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.RoomAccountService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/tenants")
public class TenantController {

    private final TenantRepository tenantRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final RoomAccountService roomAccountService;

    public TenantController(TenantRepository tenantRepository, RoomRepository roomRepository,
                             UserRepository userRepository, RoomAccountService roomAccountService) {
        this.tenantRepository = tenantRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.roomAccountService = roomAccountService;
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

    // Chi hien thi cac phong CON TRONG de chon khi them nguoi thue moi
    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("tenant", new Tenant());
        model.addAttribute("rooms", roomRepository.findByStatusOrderByRoomNo(Room.Status.TRONG));
        return "tenant-form";
    }

    // Khi sua: hien thi cac phong con trong CONG VOI phong hien tai cua nguoi thue (de van chon lai
    // duoc phong dang o), tranh tinh trang danh sach chi toan phong da co nguoi khac o.
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay nguoi thue id=" + id));

        List<Room> selectableRooms = new ArrayList<>(roomRepository.findByStatusOrderByRoomNo(Room.Status.TRONG));
        if (tenant.getRoom() != null && selectableRooms.stream().noneMatch(r -> r.getId().equals(tenant.getRoom().getId()))) {
            selectableRooms.add(tenant.getRoom());
            selectableRooms.sort(java.util.Comparator.comparing(Room::getRoomNo));
        }

        model.addAttribute("tenant", tenant);
        model.addAttribute("rooms", selectableRooms);
        return "tenant-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long id,
                        @RequestParam String fullName,
                        @RequestParam String phone,
                        @RequestParam String cccd,
                        @RequestParam String moveInDate,
                        @RequestParam Long roomId,
                        Model model) {
        boolean isNew = (id == null);
        Tenant tenant = isNew ? new Tenant() : tenantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay nguoi thue id=" + id));
        Room oldRoom = tenant.getRoom(); // null neu la them moi

        Room newRoom = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay phong id=" + roomId));

        // Phong moi chon phai dang trong, tru khi do chinh la phong hien tai cua nguoi thue nay.
        // Kiem tra THAT SU con nguoi thue nao khac dang o phong do khong (khong chi dua vao
        // Room.status, vi status co the bi lech du lieu) - dam bao MOI PHONG CHI 1 NGUOI O.
        boolean sameRoom = oldRoom != null && oldRoom.getId().equals(newRoom.getId());
        boolean roomTakenByOther = tenantRepository.findByRoom(newRoom).stream()
                .anyMatch(t -> !t.getId().equals(tenant.getId()));
        if (!sameRoom && (newRoom.getStatus() == Room.Status.DA_THUE || roomTakenByOther)) {
            model.addAttribute("tenant", tenant);
            List<Room> selectableRooms = new ArrayList<>(roomRepository.findByStatusOrderByRoomNo(Room.Status.TRONG));
            if (oldRoom != null) selectableRooms.add(oldRoom);
            model.addAttribute("rooms", selectableRooms);
            model.addAttribute("errorMessage", "Phòng " + newRoom.getRoomNo() + " đã có người thuê, vui lòng chọn phòng khác.");
            return "tenant-form";
        }

        tenant.setFullName(fullName);
        tenant.setPhone(phone);
        tenant.setCccd(cccd);
        tenant.setMoveInDate(java.time.LocalDate.parse(moveInDate));
        tenant.setRoom(newRoom);
        tenantRepository.save(tenant);

        // Phong moi: da co nguoi thue thi chuyen trang thai + mo tai khoan dang nhap cua phong
        newRoom.setStatus(Room.Status.DA_THUE);
        roomRepository.save(newRoom);
        roomAccountService.ensureAndSync(newRoom);

        // Neu doi phong: phong CU khong con ai o thi tra ve trang thai TRONG + khoa tai khoan cua phong cu
        if (oldRoom != null && !sameRoom) {
            boolean stillOccupied = !tenantRepository.findByRoom(oldRoom).isEmpty();
            if (!stillOccupied) {
                oldRoom.setStatus(Room.Status.TRONG);
                roomRepository.save(oldRoom);
            }
            roomAccountService.syncByRoomId(oldRoom.getId());
        }

        return "redirect:/tenants";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay nguoi thue id=" + id));
        Room room = tenant.getRoom();

        // Go lien ket truoc khi xoa: tai khoan dang nhap mac dinh cua phong (users.tenant_id) van
        // dang tro toi nguoi thue nay, neu xoa thang se bi loi rang buoc khoa ngoai (FK) o SQL Server.
        userRepository.findByTenant_Id(id).ifPresent(account -> {
            account.setTenant(null);
            userRepository.save(account);
        });

        tenantRepository.deleteById(id);

        // Neu day la nguoi thue cuoi cung cua phong thi tra phong ve trang thai TRONG + khoa tai khoan
        if (room != null) {
            boolean stillOccupied = !tenantRepository.findByRoom(room).isEmpty();
            if (!stillOccupied) {
                room.setStatus(Room.Status.TRONG);
                roomRepository.save(room);
            }
            roomAccountService.syncByRoomId(room.getId());
        }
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
