package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Role;
import com.example.duanqlpt.entity.Tenant;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.TenantRepository;
import com.example.duanqlpt.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// ADMIN quan ly TAI KHOAN DANG NHAP (User) cua nguoi thue (TENANT).
// Khac voi TenantController (quan ly HO SO nguoi thue: ten, SDT, CCCD, phong...), controller nay
// quan ly tai khoan dang nhap gan voi ho so do: username, mat khau, trang thai khoa/mo khoa.
@Controller
@RequestMapping("/admin/accounts")
public class AccountAdminController {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountAdminController(UserRepository userRepository, TenantRepository tenantRepository,
                                   PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("accounts", userRepository.findByRoleOrderByFullName(Role.TENANT));
        return "admin-accounts";
    }

    // Tao tai khoan moi cho mot nguoi thue CHUA co tai khoan dang nhap
    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("account", new User());
        model.addAttribute("availableTenants", tenantsWithoutAccount());
        return "admin-account-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User account = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản id=" + id));
        model.addAttribute("account", account);
        model.addAttribute("availableTenants", List.of()); // khi sua thi khong doi nguoi thue gan voi tai khoan
        return "admin-account-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long id,
                        @RequestParam String username,
                        @RequestParam String fullName,
                        @RequestParam(required = false) String phone,
                        @RequestParam(required = false) Long tenantId,
                        @RequestParam(required = false) String password) {
        User account;
        if (id != null) {
            account = userRepository.findById(id).orElseThrow();
            account.setFullName(fullName);
            account.setPhone(phone);
            // Doi username chi khi khac va chua bi trung
            if (!account.getUsername().equals(username) && !userRepository.existsByUsername(username)) {
                account.setUsername(username);
            }
            // Chi doi mat khau neu ADMIN co nhap mat khau moi
            if (password != null && !password.isBlank()) {
                account.setPassword(passwordEncoder.encode(password));
            }
        } else {
            account = new User();
            account.setUsername(username);
            account.setFullName(fullName);
            account.setPhone(phone);
            account.setRole(Role.TENANT);
            account.setEnabled(true);
            account.setPassword(passwordEncoder.encode(password != null && !password.isBlank() ? password : "tenant123"));
            if (tenantId != null) {
                Tenant tenant = tenantRepository.findById(tenantId).orElseThrow();
                account.setTenant(tenant);
            }
        }
        userRepository.save(account);
        return "redirect:/admin/accounts";
    }

    // Khoa / mo khoa tai khoan (nguoi thue bi khoa se khong dang nhap duoc nua)
    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id) {
        User account = userRepository.findById(id).orElseThrow();
        account.setEnabled(!account.isEnabled());
        userRepository.save(account);
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        userRepository.deleteById(id);
        return "redirect:/admin/accounts";
    }

    // Danh sach ho so nguoi thue chua duoc gan tai khoan dang nhap nao, de ADMIN chon khi tao tai khoan moi
    private List<Tenant> tenantsWithoutAccount() {
        Set<Long> tenantIdsWithAccount = userRepository.findByRoleOrderByFullName(Role.TENANT).stream()
                .filter(u -> u.getTenant() != null)
                .map(u -> u.getTenant().getId())
                .collect(Collectors.toSet());
        return tenantRepository.findAll().stream()
                .filter(t -> !tenantIdsWithAccount.contains(t.getId()))
                .toList();
    }
}
