package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Bill;
import com.example.duanqlpt.entity.PaymentSetting;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.PaymentSettingRepository;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.FileStorageService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/bills")
public class BillController {

    private static final String UPLOAD_SUBDIR = "bills";

    private final BillRepository billRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final PaymentSettingRepository paymentSettingRepository;

    public BillController(BillRepository billRepository, RoomRepository roomRepository, UserRepository userRepository,
                           FileStorageService fileStorageService, PaymentSettingRepository paymentSettingRepository) {
        this.billRepository = billRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.paymentSettingRepository = paymentSettingRepository;
    }

    // STAFF (nhan vien quan ly day) chi thay hoa don cua cac phong trong day minh phu trach
    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model, Authentication authentication) {
        billRepository.promoteOverdueBills(); // tu dong chuyen hoa don da qua han tu UNPAID -> OVERDUE
        String staffBlock = managedBlockOf(authentication);

        var bills = (staffBlock != null ? billRepository.findByRoom_BlockOrderByDueDateDesc(staffBlock) : billRepository.findAll())
                .stream()
                .filter(b -> status == null || status.isBlank() || b.getStatus().name().equals(status))
                .toList();

        model.addAttribute("bills", bills);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("today", LocalDate.now());
        return "bills";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("rooms", roomRepository.findAll());
        return "bill-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam Long roomId,
                        @RequestParam String month,
                        @RequestParam Long amount,
                        @RequestParam String dueDate,
                        @RequestParam(required = false) Long rentAmount,
                        @RequestParam(required = false) Long electricAmount,
                        @RequestParam(required = false) Long waterAmount,
                        @RequestParam(required = false) Long serviceAmount) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        LocalDate due = LocalDate.parse(dueDate);
        // Chi gan OVERDUE ngay tu dau neu han thanh toan da o trong qua khu; con lai la UNPAID (chua toi han)
        Bill.Status initialStatus = due.isBefore(LocalDate.now()) ? Bill.Status.OVERDUE : Bill.Status.UNPAID;
        Bill bill = new Bill(room, month, amount, due, initialStatus);
        // Chi tiet tien thue/dien/nuoc/dich vu la tuy chon: chi luu khi nguoi dung co nhap
        bill.setRentAmount(rentAmount);
        bill.setElectricAmount(electricAmount);
        bill.setWaterAmount(waterAmount);
        bill.setServiceAmount(serviceAmount);
        billRepository.save(bill);
        return "redirect:/bills";
    }

    // Tra ve mot manh HTML (khong co sidebar/layout) de nhung vao modal "Chi tiet hoa don"
    // duoc goi tu khu vuc tu quan cua nguoi thue (/my-room). Nguoi thue chi xem duoc hoa don cua phong minh.
    @GetMapping("/{id}/detail")
    public String detail(@PathVariable Long id, Model model, Authentication authentication) {
        Bill bill = billRepository.findById(id).orElseThrow();
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        boolean isTenant = user.getRole().name().equals("TENANT");
        if (isTenant) {
            if (user.getTenant() == null || user.getTenant().getRoom() == null
                    || !user.getTenant().getRoom().getId().equals(bill.getRoom().getId())) {
                throw new AccessDeniedException("Bạn chỉ có thể xem hóa đơn của phòng mình.");
            }
        } else {
            checkStaffOwnsRoom(authentication, bill.getRoom());
        }

        model.addAttribute("bill", bill);
        model.addAttribute("isTenantView", isTenant);
        // Anh QR + thong tin ngan hang chung, hien thi cho nguoi thue tai muc thanh toan
        model.addAttribute("paymentSetting", paymentSettingRepository.findById(1L).orElse(null));
        return "bill-detail";
    }

    // ADMIN hoac STAFF quan ly day tuong ung xac nhan da thu tien (tu OVERDUE hoac PENDING_CONFIRM -> PAID)
    @PostMapping("/{id}/paid")
    public String markPaid(@PathVariable Long id, Authentication authentication) {
        Bill bill = billRepository.findById(id).orElseThrow();
        checkStaffOwnsRoom(authentication, bill.getRoom());
        bill.setStatus(Bill.Status.PAID);
        billRepository.save(bill);
        return "redirect:/bills";
    }

    // Nguoi thue tu bao da chuyen khoan cho hoa don cua chinh minh, co the dinh kem anh bill/chung tu
    // chuyen khoan, cho nhan vien xac nhan lai
    @PostMapping("/{id}/report-paid")
    public String reportPaid(@PathVariable Long id,
                              @RequestParam(required = false) MultipartFile proof,
                              Authentication authentication) {
        Bill bill = billRepository.findById(id).orElseThrow();
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        if (user.getTenant() == null || user.getTenant().getRoom() == null
                || !user.getTenant().getRoom().getId().equals(bill.getRoom().getId())) {
            throw new AccessDeniedException("Bạn chỉ có thể báo thanh toán cho hóa đơn của phòng mình.");
        }
        if (bill.getStatus() == Bill.Status.OVERDUE || bill.getStatus() == Bill.Status.UNPAID) {
            String storedProof = fileStorageService.storeImage(proof, UPLOAD_SUBDIR);
            if (storedProof != null) {
                bill.setTransferProofPath(storedProof);
            }
            bill.setTransferSubmittedAt(LocalDateTime.now());
            bill.setStatus(Bill.Status.PENDING_CONFIRM);
            billRepository.save(bill);
        }
        return "redirect:/my-room";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        billRepository.deleteById(id);
        return "redirect:/bills";
    }

    private void checkStaffOwnsRoom(Authentication authentication, Room room) {
        String staffBlock = managedBlockOf(authentication);
        if (staffBlock != null && !staffBlock.equals(room.getBlock())) {
            throw new AccessDeniedException("Bạn không có quyền xác nhận hóa đơn thuộc dãy " + room.getBlock());
        }
    }

    private String managedBlockOf(Authentication authentication) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (!isStaff) return null;
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        return user != null ? user.getManagedBlock() : null;
    }
}
