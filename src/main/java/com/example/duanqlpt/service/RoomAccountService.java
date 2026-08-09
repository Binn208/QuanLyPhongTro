package com.example.duanqlpt.service;

import com.example.duanqlpt.entity.Role;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.entity.Tenant;
import com.example.duanqlpt.entity.User;
import com.example.duanqlpt.repository.TenantRepository;
import com.example.duanqlpt.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Quan ly TAI KHOAN DANG NHAP MAC DINH gan CO DINH voi tung phong tro (moi phong 1 tai khoan).
 * - Khi tao phong moi         -> tu dong tao 1 tai khoan (vai tro TENANT) cho phong do, mac dinh bi khoa.
 * - Khi phong CO nguoi thue   -> tai khoan duoc MO KHOA, dong bo ho ten / SDT theo nguoi thue moi nhat.
 * - Khi phong BO TRONG        -> tai khoan bi KHOA lai (khong dang nhap duoc), go lien ket ho so nguoi thue.
 * Mat khau mac dinh: "matkhau123" (ADMIN co the doi lai trong man Tai khoan nguoi thue).
 */
@Service
public class RoomAccountService {

    public static final String DEFAULT_PASSWORD = "matkhau123";

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;

    public RoomAccountService(UserRepository userRepository, TenantRepository tenantRepository,
                               PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Dam bao phong da co tai khoan mac dinh (tao moi neu chua co), sau do dong bo trang thai dang nhap.
    @Transactional
    public User ensureAndSync(Room room) {
        User account = userRepository.findByRoom_Id(room.getId()).orElse(null);
        if (account == null) {
            account = new User();
            account.setUsername(generateUsername(room));
            account.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
            account.setRole(Role.TENANT);
            account.setRoom(room);
            account.setFullName("Phòng " + room.getRoomNo());
        }
        return syncInternal(room, account);
    }

    // Goi khi trang thai/thanh vien cua phong thay doi (them/xoa nguoi thue, ket thuc hop dong...)
    @Transactional
    public void syncByRoomId(Long roomId) {
        userRepository.findByRoom_Id(roomId).ifPresent(account -> {
            Room room = account.getRoom();
            syncInternal(room, account);
        });
    }

    private User syncInternal(Room room, User account) {
        List<Tenant> tenants = tenantRepository.findByRoom(room);
        Tenant current = tenants.stream()
                .max(Comparator.comparing(Tenant::getMoveInDate, Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElse(null);

        boolean occupied = room.getStatus() == Room.Status.DA_THUE && current != null;
        account.setEnabled(occupied);

        if (occupied) {
            account.setTenant(current);
            account.setFullName(current.getFullName());
            if (current.getPhone() != null && !current.getPhone().isBlank()) {
                account.setPhone(current.getPhone());
            }
        } else {
            account.setTenant(null);
            account.setFullName("Phòng " + room.getRoomNo());
        }

        return userRepository.save(account);
    }

    // Sinh ten dang nhap tu so phong, vi du "A101" -> "a101". Neu bi trung (hiem khi xay ra)
    // thi them hau to so thu tu.
    private String generateUsername(Room room) {
        String base = normalize(room.getRoomNo());
        if (base.isBlank()) {
            base = "phong" + room.getId();
        }
        String candidate = base;
        int i = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = base + i;
            i++;
        }
        return candidate;
    }

    private String normalize(String input) {
        String withoutDiacritics = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return Pattern.compile("[^a-zA-Z0-9]").matcher(withoutDiacritics).replaceAll("").toLowerCase();
    }
}
