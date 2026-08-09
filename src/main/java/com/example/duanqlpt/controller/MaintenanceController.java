package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.MaintenanceRequest;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.MaintenanceRequestRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.FileStorageService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

// Yeu cau bao tri / sua chua:
// - TENANT: gui yeu cau moi va xem cac yeu cau cua chinh minh
// - STAFF (quan ly day) / ADMIN: xem va cap nhat trang thai cac yeu cau (trong pham vi day quan ly),
//   co the tai len anh SAU KHI da xu ly xong de nguoi thue xem lai ket qua
@Controller
@RequestMapping("/maintenance")
public class MaintenanceController {

    private static final String UPLOAD_SUBDIR = "maintenance";

    private final MaintenanceRequestRepository maintenanceRequestRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    public MaintenanceController(MaintenanceRequestRepository maintenanceRequestRepository, UserRepository userRepository,
                                  FileStorageService fileStorageService) {
        this.maintenanceRequestRepository = maintenanceRequestRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
    }

    // Co the loc theo trang thai xu ly: /maintenance?status=PENDING|IN_PROGRESS|DONE
    // (mac dinh khong truyen thi xem tat ca). "Chua hoan thanh" gom PENDING + IN_PROGRESS,
    // "Da hoan thanh" la DONE - dung tham so status=UNRESOLVED / DONE tu giao dien de loc nhanh.
    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model, Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        java.util.List<MaintenanceRequest> requests;
        if (user.getRole().name().equals("TENANT")) {
            requests = (user.getTenant() == null)
                    ? java.util.List.of()
                    : maintenanceRequestRepository.findByTenant_IdOrderByCreatedDateDesc(user.getTenant().getId());
        } else if (user.getRole().name().equals("STAFF") && user.getManagedBlock() != null) {
            requests = maintenanceRequestRepository.findByRoom_BlockOrderByCreatedDateDesc(user.getManagedBlock());
        } else {
            requests = maintenanceRequestRepository.findAllByOrderByCreatedDateDesc();
        }

        if (status != null && !status.isBlank()) {
            if (status.equals("UNRESOLVED")) {
                requests = requests.stream()
                        .filter(r -> r.getStatus() != MaintenanceRequest.Status.DONE)
                        .toList();
            } else {
                requests = requests.stream()
                        .filter(r -> r.getStatus().name().equals(status))
                        .toList();
            }
        }

        model.addAttribute("requests", requests);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("currentRole", user.getRole().name());
        return "maintenance";
    }

    // Chi TENANT co phong moi duoc tao yeu cau bao tri, va chi cho phong cua chinh minh
    @GetMapping("/new")
    public String newForm(Model model, Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        if (user.getTenant() == null || user.getTenant().getRoom() == null) {
            return "redirect:/my-room";
        }
        model.addAttribute("room", user.getTenant().getRoom());
        return "maintenance-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam String description,
                        @RequestParam(required = false) MultipartFile photo,
                        Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        if (user.getTenant() == null || user.getTenant().getRoom() == null) {
            throw new AccessDeniedException("Tài khoản của bạn chưa được gắn với phòng nào.");
        }
        Room room = user.getTenant().getRoom();
        MaintenanceRequest request = new MaintenanceRequest(room, user.getTenant(), description);
        request.setPhotoPath(fileStorageService.storeImage(photo, UPLOAD_SUBDIR));
        maintenanceRequestRepository.save(request);
        return "redirect:/my-room";
    }

    // STAFF/ADMIN cap nhat trang thai xu ly yeu cau (trong pham vi day minh quan ly neu la STAFF).
    // Co the dinh kem anh sau khi sua xong (afterPhoto) de nguoi thue xem lai ket qua xu ly.
    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                                @RequestParam MaintenanceRequest.Status status,
                                @RequestParam(required = false) String staffNote,
                                @RequestParam(required = false) MultipartFile afterPhoto,
                                Authentication authentication) {
        MaintenanceRequest req = maintenanceRequestRepository.findById(id).orElseThrow();
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        if (user.getRole().name().equals("STAFF") && user.getManagedBlock() != null
                && !user.getManagedBlock().equals(req.getRoom().getBlock())) {
            throw new AccessDeniedException("Bạn không có quyền xử lý yêu cầu thuộc dãy " + req.getRoom().getBlock());
        }

        req.setStatus(status);
        req.setStaffNote(staffNote);

        String storedAfterPhoto = fileStorageService.storeImage(afterPhoto, UPLOAD_SUBDIR);
        if (storedAfterPhoto != null) {
            req.setAfterPhotoPath(storedAfterPhoto);
        }

        maintenanceRequestRepository.save(req);
        return "redirect:/maintenance";
    }

    // Xoa yeu cau bao tri (ADMIN/STAFF trong pham vi day quan ly). TENANT khong duoc xoa.
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Authentication authentication) {
        MaintenanceRequest req = maintenanceRequestRepository.findById(id).orElseThrow();
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        if (user.getRole().name().equals("TENANT")) {
            throw new AccessDeniedException("Bạn không có quyền xóa yêu cầu bảo trì.");
        }
        if (user.getRole().name().equals("STAFF") && user.getManagedBlock() != null
                && !user.getManagedBlock().equals(req.getRoom().getBlock())) {
            throw new AccessDeniedException("Bạn không có quyền xóa yêu cầu thuộc dãy " + req.getRoom().getBlock());
        }

        maintenanceRequestRepository.deleteById(id);
        return "redirect:/maintenance";
    }
}
