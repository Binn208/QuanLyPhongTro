package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Bill;
import com.example.duanqlpt.entity.Contract;
import com.example.duanqlpt.entity.MaintenanceRequest;
import com.example.duanqlpt.entity.Role;
import com.example.duanqlpt.entity.Tenant;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.ContractRepository;
import com.example.duanqlpt.repository.MaintenanceRequestRepository;
import com.example.duanqlpt.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.LocalDate;

// Khu vuc tu quan cua nguoi thue (TENANT): xem phong / hop dong / hoa don cua chinh minh
@Controller
public class TenantPortalController {

    private final UserRepository userRepository;
    private final BillRepository billRepository;
    private final ContractRepository contractRepository;
    private final MaintenanceRequestRepository maintenanceRequestRepository;

    public TenantPortalController(UserRepository userRepository, BillRepository billRepository,
                                   ContractRepository contractRepository,
                                   MaintenanceRequestRepository maintenanceRequestRepository) {
        this.userRepository = userRepository;
        this.billRepository = billRepository;
        this.contractRepository = contractRepository;
        this.maintenanceRequestRepository = maintenanceRequestRepository;
    }

    @GetMapping("/my-room")
    public String myRoom(Model model, Authentication authentication) {
        billRepository.promoteOverdueBills(); // tu dong chuyen hoa don da qua han tu UNPAID -> OVERDUE
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        Tenant tenant = user.getTenant();

        if (tenant == null || tenant.getRoom() == null) {
            model.addAttribute("noTenant", true);
            return "my-room";
        }

        var bills = billRepository.findByRoomOrderByDueDateDesc(tenant.getRoom());
        var contracts = contractRepository.findByRoomOrderByStartDateDesc(tenant.getRoom());
        var requests = maintenanceRequestRepository.findByTenant_IdOrderByCreatedDateDesc(tenant.getId());

        long overdueCount = bills.stream().filter(b -> b.getStatus() == Bill.Status.OVERDUE).count();

        // Nhan vien dang phu trach day cua phong nay, de nguoi thue biet lien he ai khi can (co the khong co)
        User staffContact = userRepository.findFirstByRoleAndManagedBlock(Role.STAFF, tenant.getRoom().getBlock())
                .orElse(null);

        model.addAttribute("tenant", tenant);
        model.addAttribute("room", tenant.getRoom());
        model.addAttribute("bills", bills);
        model.addAttribute("contracts", contracts);
        model.addAttribute("requests", requests);
        model.addAttribute("overdueCount", overdueCount);
        model.addAttribute("staffContact", staffContact);
        model.addAttribute("today", LocalDate.now());
        return "my-room";
    }

    // Tra ve mot manh HTML (khong co sidebar/layout) de nhung vao modal "Chi tiet hop dong"
    // tren trang tu quan cua nguoi thue. Chi xem duoc hop dong cua chinh phong minh dang thue.
    @GetMapping("/my-room/contracts/{id}/detail")
    public String contractDetail(@PathVariable Long id, Model model, Authentication authentication) {
        Contract contract = contractRepository.findById(id).orElseThrow();
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        Tenant tenant = user.getTenant();

        if (tenant == null || tenant.getRoom() == null || !tenant.getRoom().getId().equals(contract.getRoom().getId())) {
            throw new AccessDeniedException("Bạn chỉ có thể xem hợp đồng của phòng mình.");
        }

        model.addAttribute("contract", contract);
        return "contract-detail";
    }
}
