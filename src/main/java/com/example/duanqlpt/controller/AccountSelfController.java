package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.TenantRepository;
import com.example.duanqlpt.repository.UserRepository;
import com.example.duanqlpt.service.PasswordCipher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

// Khu vuc TU CAP NHAT tai khoan cua chinh nguoi dung (TENANT hoac ADMIN): ten dang nhap,
// ho ten, so dien thoai, doi mat khau.
// Khac voi AccountAdminController (ADMIN quan ly tai khoan cua NGUOI KHAC), controller nay chi cho phep
// nguoi dung dang nhap sua thong tin CUA CHINH MINH.
@Controller
public class AccountSelfController {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordCipher passwordCipher;

    public AccountSelfController(UserRepository userRepository, TenantRepository tenantRepository,
                                 PasswordEncoder passwordEncoder, PasswordCipher passwordCipher) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordCipher = passwordCipher;
    }

    @GetMapping("/my-account")
    public String myAccount(Model model, Authentication authentication,
                            @RequestParam(required = false) String updated,
                            @RequestParam(required = false) String error) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        model.addAttribute("account", user);
        model.addAttribute("updated", updated != null);
        model.addAttribute("error", error);
        return "my-account";
    }

    // Cap nhat ten dang nhap / ho ten / so dien thoai. Neu co nhap mat khau moi thi phai nhap dung mat khau hien tai.
    @PostMapping("/my-account/save")
    public String save(@RequestParam(required = false) String username,
                       @RequestParam String fullName,
                       @RequestParam(required = false) String phone,
                       @RequestParam(required = false) String currentPassword,
                       @RequestParam(required = false) String newPassword,
                       Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName()).orElseThrow();

        if (newPassword != null && !newPassword.isBlank()) {
            if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
                return "redirect:/my-account?error=wrongpassword";
            }
            user.setPassword(passwordEncoder.encode(newPassword));
            user.setPasswordPlainEnc(passwordCipher.encrypt(newPassword));
        }

        if (username != null && !username.isBlank() && !username.equals(user.getUsername())) {
            if (userRepository.existsByUsername(username)) {
                return "redirect:/my-account?error=usernametaken";
            }
            user.setUsername(username);
        }

        user.setFullName(fullName);
        user.setPhone(phone);
        // Dong bo lai ten/SDT trong ho so nguoi thue (Tenant) neu tai khoan co gan voi mot ho so
        if (user.getTenant() != null) {
            user.getTenant().setFullName(fullName);
            if (phone != null && !phone.isBlank()) {
                user.getTenant().setPhone(phone);
            }
            tenantRepository.save(user.getTenant());
        }

        userRepository.save(user);
        return "redirect:/my-account?updated=true";
    }
}