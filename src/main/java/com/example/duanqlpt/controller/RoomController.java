package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.ContractRepository;
import com.example.duanqlpt.repository.MaintenanceRequestRepository;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.RoomAccountService;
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
    private final RoomAccountService roomAccountService;

    public RoomController(RoomRepository roomRepository, UserRepository userRepository,
                           ContractRepository contractRepository, BillRepository billRepository,
                           MaintenanceRequestRepository maintenanceRequestRepository,
                           RoomAccountService roomAccountService) {
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.contractRepository = contractRepository;
        this.billRepository = billRepository;
        this.maintenanceRequestRepository = maintenanceRequestRepository;
        this.roomAccountService = roomAccountService;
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

    // LUU Y: khong duoc save() truc tiep doi tuong "room" duoc bind tu form, vi doi tuong nay
    // chi co cac truong tren form (roomNo, block, area, price, status) - danh sach tenants/bills/contracts
    // se la null. Neu save() thang doi tuong nay, Hibernate merge() se coi nhu cac danh sach con (co
    // cascade = ALL, orphanRemoval = true) khong con duoc tham chieu nua va nem loi
    // "A collection with cascade=all-delete-orphan was no longer referenced by the owning entity",
    // day chinh la loi xay ra khi SUA mot phong da co nguoi thue / hoa don / hop dong.
    // Cach sua: lay ban ghi phong DANG DUOC QUAN LY tu CSDL roi chi cap nhat cac truong duoc phep sua,
    // giu nguyen cac danh sach lien ket.
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute Room room, Model model) {
        // So phong khong duoc trung voi phong khac (khac chinh no khi dang sua)
        var duplicate = roomRepository.findByRoomNo(room.getRoomNo()).orElse(null);
        if (duplicate != null && (room.getId() == null || !duplicate.getId().equals(room.getId()))) {
            model.addAttribute("room", room);
            model.addAttribute("errorMessage", "Số phòng " + room.getRoomNo() + " đã tồn tại, vui lòng chọn số phòng khác.");
            return "room-form";
        }

        Room target;
        boolean isNew = room.getId() == null;
        if (!isNew) {
            target = roomRepository.findById(room.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phòng id=" + room.getId()));
        } else {
            target = new Room();
        }

        target.setRoomNo(room.getRoomNo());
        target.setBlock(room.getBlock());
        target.setArea(room.getArea());
        target.setPrice(room.getPrice());
        target.setStatus(room.getStatus());

        Room saved = roomRepository.save(target);

        // Moi phong luon co dung 1 tai khoan dang nhap mac dinh; tao neu chua co va dong bo
        // trang thai mo/khoa theo trang thai TRONG / DA_THUE vua luu.
        roomAccountService.ensureAndSync(saved);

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
        Room saved = roomRepository.save(room);
        roomAccountService.ensureAndSync(saved);
        return "redirect:/rooms";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        // Tai khoan mac dinh gan voi phong (neu co) se bi xoa theo do rang buoc khoa ngoai room_id,
        // nen phai xoa tai khoan truoc khi xoa phong.
        userRepository.findByRoom_Id(id).ifPresent(userRepository::delete);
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
