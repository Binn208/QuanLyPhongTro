package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.RoomRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.RoomAccountService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ADMIN quan ly TAI KHOAN DANG NHAP MAC DINH cua tung phong (1 phong = 1 tai khoan, xem RoomAccountService).
// Tai khoan tu dong duoc tao khi tao phong va tu dong mo/khoa theo phong co nguoi thue hay khong,
// nen man hinh nay hien THI TAT CA cac phong (ke ca phong con trong chua co ai o) de ADMIN nam duoc
// toan bo tinh trang tai khoan, va chi cho phep SUA thong tin dang nhap (khong tao/xoa thu cong).
@Controller
@RequestMapping("/admin/accounts")
public class AccountAdminController {

    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final RoomAccountService roomAccountService;
    private final PasswordEncoder passwordEncoder;

    public AccountAdminController(UserRepository userRepository, RoomRepository roomRepository,
                                   RoomAccountService roomAccountService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.roomAccountService = roomAccountService;
        this.passwordEncoder = passwordEncoder;
    }

    // Danh sach TOAN BO phong kem tai khoan tuong ung (tu tao neu phong nao do chua co,
    // vi du phong vua duoc tao truoc khi tinh nang nay ton tai).
    @GetMapping
    public String list(Model model) {
        List<Room> rooms = roomRepository.findAllByOrderByRoomNo();
        Map<Room, User> accountsByRoom = new LinkedHashMap<>();
        for (Room room : rooms) {
            accountsByRoom.put(room, roomAccountService.ensureAndSync(room));
        }
        model.addAttribute("accountsByRoom", accountsByRoom);
        return "admin-accounts";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User account = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản id=" + id));
        model.addAttribute("account", account);
        return "admin-account-form";
    }

    // Chi cho sua username / ho ten hien thi / SDT / dat lai mat khau.
    // Ho ten va SDT se bi tai tao dong bo lai theo nguoi thue hien tai vao lan phong doi trang thai
    // ke tiep (xem RoomAccountService) - phan sua o day chu yeu dung de doi ten dang nhap / mat khau.
    @PostMapping("/save")
    public String save(@RequestParam Long id,
                        @RequestParam String username,
                        @RequestParam(required = false) String phone,
                        @RequestParam(required = false) String password) {
        User account = userRepository.findById(id).orElseThrow();

        if (!account.getUsername().equals(username) && !userRepository.existsByUsername(username)) {
            account.setUsername(username);
        }
        account.setPhone(phone);
        if (password != null && !password.isBlank()) {
            account.setPassword(passwordEncoder.encode(password));
        }

        userRepository.save(account);
        return "redirect:/admin/accounts";
    }
}
