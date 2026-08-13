package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Contract;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.Tenant;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.ContractRepository;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.TenantRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.RoomAccountService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/contracts")
public class ContractController {

    // Cac moc gia han / thoi han hop dong duoc phep chon: 3, 6, 12, 24 thang
    private static final int[] ALLOWED_MONTHS = {3, 6, 12, 24};

    private final ContractRepository contractRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RoomAccountService roomAccountService;

    public ContractController(ContractRepository contractRepository, RoomRepository roomRepository,
                               TenantRepository tenantRepository, UserRepository userRepository,
                               RoomAccountService roomAccountService) {
        this.contractRepository = contractRepository;
        this.roomRepository = roomRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.roomAccountService = roomAccountService;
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
    public String newForm(Model model) {
        model.addAttribute("rooms", roomRepository.findAll());
        return "contract-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam Long roomId,
                        @RequestParam String tenantName,
                        @RequestParam String startDate,
                        @RequestParam String endDate,
                        Model model) {
        Room room = roomRepository.findById(roomId).orElseThrow();

        // Moi phong chi duoc phep co 1 hop dong ACTIVE tai 1 thoi diem: khong cho tao them
        // hop dong thu 2 cho cung 1 phong, phai dung "Gia han" tren hop dong dang co.
        if (hasActiveContract(room)) {
            model.addAttribute("rooms", roomRepository.findAll());
            model.addAttribute("errorMessage", "Phòng " + room.getRoomNo() +
                    " đã có hợp đồng đang hiệu lực. Vui lòng gia hạn hợp đồng hiện tại thay vì tạo hợp đồng mới.");
            return "contract-form";
        }

        Contract contract = new Contract(room, tenantName, LocalDate.parse(startDate),
                LocalDate.parse(endDate), Contract.Status.ACTIVE);
        contractRepository.save(contract);
        return "redirect:/contracts";
    }

    // Gia han hop dong them 3 / 6 / 12 / 24 thang tinh tu ngay ket thuc hien tai
    // (neu hop dong da het han, tinh tu hom nay de tranh ngay ket thuc bi lui ve qua khu)
    @PostMapping("/{id}/renew")
    public String renew(@PathVariable Long id, @RequestParam(defaultValue = "12") int months) {
        Contract c = contractRepository.findById(id).orElseThrow();
        int safeMonths = isAllowedMonths(months) ? months : 12;

        LocalDate base = (c.getEndDate() != null && c.getEndDate().isAfter(LocalDate.now()))
                ? c.getEndDate() : LocalDate.now();
        c.setEndDate(base.plusMonths(safeMonths));
        c.setStatus(Contract.Status.ACTIVE);
        contractRepository.save(c);
        return "redirect:/contracts";
    }

    @PostMapping("/{id}/end")
    public String end(@PathVariable Long id) {
        Contract c = contractRepository.findById(id).orElseThrow();
        Room room = c.getRoom();

        // Bam "Ket thuc" se XOA HAN hop dong nay (khong chi doi trang thai sang ENDED),
        // de phong ngay lap tuc duoc coi la khong con hop dong nao va co the tao hop dong moi.
        contractRepository.delete(c);

        // Chi tra phong ve TRONG neu phong khong con nguoi thue nao khac dang o
        boolean stillOccupied = !tenantRepository.findByRoom(room).isEmpty();
        if (!stillOccupied) {
            room.setStatus(Room.Status.TRONG);
            roomRepository.save(room);
        }
        roomAccountService.syncByRoomId(room.getId());

        return "redirect:/contracts";
    }

    // ===== Tao nhanh hop dong dua tren CCCD / SDT nguoi thue =====

    // Vao trang nay theo 2 cach:
    // 1) tenantId: bam nut "Hợp đồng nhanh" ngay tren dong nguoi thue o trang Quan ly nguoi thue (/tenants)
    //    -> lay thang thong tin nguoi thue do, khong can nhap lai.
    // 2) query (CCCD/SDT): nhap thu cong de tim nguoi thue (giu lai de linh hoat khi khong nho la ai bam vao).
    @GetMapping("/quick-new")
    public String quickNewForm(@RequestParam(required = false) Long tenantId,
                                @RequestParam(required = false) String query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("allowedMonths", ALLOWED_MONTHS);
        model.addAttribute("fromTenantId", tenantId);

        Tenant tenant = null;
        if (tenantId != null) {
            tenant = tenantRepository.findById(tenantId).orElse(null);
            if (tenant == null) {
                model.addAttribute("notFound", true);
                model.addAttribute("errorMessage", "Không tìm thấy người thuê đã chọn.");
            }
        } else if (query != null && !query.isBlank()) {
            tenant = findTenantByCccdOrPhone(query.trim());
            if (tenant == null) {
                model.addAttribute("notFound", true);
            }
        }

        if (tenant != null) {
            if (tenant.getRoom() == null) {
                model.addAttribute("notFound", true);
                model.addAttribute("errorMessage", "Người thuê \"" + tenant.getFullName() + "\" chưa được gán vào phòng nào.");
            } else {
                model.addAttribute("tenant", tenant);
            }
        }
        return "contract-quick-form";
    }

    @PostMapping("/quick-save")
    public String quickSave(@RequestParam Long tenantId,
                             @RequestParam int months,
                             @RequestParam(required = false) String startDate,
                             Model model) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay nguoi thue id=" + tenantId));
        Room room = tenant.getRoom();
        if (room == null) {
            throw new IllegalArgumentException("Nguoi thue chua duoc gan phong");
        }

        // Moi phong chi duoc phep co 1 hop dong ACTIVE: neu phong da co hop dong dang hieu luc
        // thi khong tao them, phai gia han hop dong hien tai o trang /contracts.
        if (hasActiveContract(room)) {
            model.addAttribute("allowedMonths", ALLOWED_MONTHS);
            model.addAttribute("tenant", tenant);
            model.addAttribute("fromTenantId", tenantId);
            model.addAttribute("notFound", true);
            model.addAttribute("errorMessage", "Phòng " + room.getRoomNo() +
                    " đã có hợp đồng đang hiệu lực. Vui lòng vào mục Hợp đồng để gia hạn thay vì tạo mới.");
            return "contract-quick-form";
        }

        int safeMonths = isAllowedMonths(months) ? months : 12;
        LocalDate start = (startDate != null && !startDate.isBlank()) ? LocalDate.parse(startDate) : LocalDate.now();

        Contract contract = new Contract(room, tenant.getFullName(), start, start.plusMonths(safeMonths), Contract.Status.ACTIVE);
        contractRepository.save(contract);

        room.setStatus(Room.Status.DA_THUE);
        roomRepository.save(room);
        roomAccountService.ensureAndSync(room);

        return "redirect:/contracts";
    }

    private Tenant findTenantByCccdOrPhone(String query) {
        return tenantRepository.findFirstByCccd(query)
                .or(() -> tenantRepository.findFirstByPhone(query))
                .orElse(null);
    }

    // Phong da co hop dong dang hieu luc (ACTIVE/EXPIRING) hay chua - dung de chan tao hop dong thu 2.
    private boolean hasActiveContract(Room room) {
        return contractRepository.findByRoomOrderByStartDateDesc(room).stream()
                .anyMatch(c -> c.getStatus() == Contract.Status.ACTIVE || c.getStatus() == Contract.Status.EXPIRING);
    }

    private boolean isAllowedMonths(int months) {
        for (int m : ALLOWED_MONTHS) if (m == months) return true;
        return false;
    }

    private String managedBlockOf(Authentication authentication) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (!isStaff) return null;
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        return user != null ? user.getManagedBlock() : null;
    }
}
