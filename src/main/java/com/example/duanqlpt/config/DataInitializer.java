package com.example.duanqlpt.config;

import com.example.duanqlpt.entity.*;
import com.example.duanqlpt.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Nap du lieu mau vao CSDL khi ung dung khoi dong lan dau (bang rooms rong).
 * Xoa class nay hoac xoa noi dung run() neu khong muon co du lieu mau.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final BillRepository billRepository;
    private final ContractRepository contractRepository;
    private final UserRepository userRepository;
    private final MaintenanceRequestRepository maintenanceRequestRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RoomRepository roomRepository, TenantRepository tenantRepository,
                           BillRepository billRepository, ContractRepository contractRepository,
                           UserRepository userRepository, MaintenanceRequestRepository maintenanceRequestRepository,
                           PasswordEncoder passwordEncoder) {
        this.roomRepository = roomRepository;
        this.tenantRepository = tenantRepository;
        this.billRepository = billRepository;
        this.contractRepository = contractRepository;
        this.userRepository = userRepository;
        this.maintenanceRequestRepository = maintenanceRequestRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedStaffAccounts(); // luon kiem tra rieng, khong phu thuoc vao du lieu phong da nap hay chua

        if (roomRepository.count() > 0) {
            seedTenantAccounts(); // phong da co tu lan chay truoc -> chi can dam bao tai khoan nguoi thue ton tai
            return;
        }

        String[][] roomData = {
                // roomNo, block, area, price, status
                {"A101","A","20","2500000","DA_THUE"}, {"A102","A","20","2500000","DA_THUE"},
                {"A103","A","18","2400000","TRONG"},   {"A104","A","20","2800000","DA_THUE"},
                {"A105","A","20","2500000","DA_THUE"}, {"A106","A","18","2400000","TRONG"},
                {"B201","B","22","3000000","DA_THUE"}, {"B202","B","22","3000000","DA_THUE"},
                {"B203","B","22","3000000","DA_THUE"}, {"B204","B","22","3000000","DA_THUE"},
                {"B205","B","20","2900000","TRONG"},   {"B206","B","24","3200000","DA_THUE"},
                {"C301","C","20","2700000","DA_THUE"}, {"C302","C","20","2700000","DA_THUE"},
                {"C303","C","20","2700000","DA_THUE"}, {"C304","C","18","2600000","TRONG"},
                {"C305","C","22","2900000","DA_THUE"}, {"C306","C","22","2900000","DA_THUE"},
                {"D401","D","24","3100000","TRONG"},   {"D402","D","24","3100000","DA_THUE"},
                {"D403","D","24","3100000","DA_THUE"}, {"D404","D","24","3100000","DA_THUE"},
                {"D405","D","24","3100000","DA_THUE"}, {"D406","D","26","3300000","DA_THUE"},
        };
        for (String[] r : roomData) {
            roomRepository.save(new Room(r[0], r[1], Integer.parseInt(r[2]), Long.parseLong(r[3]),
                    Room.Status.valueOf(r[4])));
        }

        String[][] tenantData = {
                // name, phone, cccd, moveIn, roomNo
                {"Nguyen Van Long","0912345671","001234567891","2025-03-15","A101"},
                {"Tran Thi Mai","0912345672","001234567892","2025-04-01","A102"},
                {"Le Van Hung","0912345673","001234567893","2026-01-15","A104"},
                {"Pham Thi Hoa","0912345674","001234567894","2025-06-10","A105"},
                {"Do Van Tung","0912345675","001234567895","2025-02-20","B201"},
                {"Vu Thi Ngoc","0912345676","001234567896","2025-05-05","B202"},
                {"Hoang Van Nam","0912345677","001234567897","2025-07-12","B203"},
                {"Bui Thi Linh","0912345678","001234567898","2025-08-01","B204"},
                {"Ngo Van Duc","0912345679","001234567899","2025-09-15","B206"},
                {"Dang Thi Thu","0912345680","001234567800","2025-03-20","C301"},
                {"Trinh Van Son","0912345681","001234567801","2025-04-18","C302"},
                {"Ly Thi Hang","0912345682","001234567802","2025-05-22","C303"},
                {"Phan Van Kien","0912345683","001234567803","2025-10-01","C305"},
                {"Duong Thi Yen","0912345684","001234567804","2025-08-15","C306"},
                {"Mai Van Phuc","0912345685","001234567805","2025-06-01","D402"},
                {"Cao Thi Nhung","0912345686","001234567806","2025-07-01","D403"},
                {"Dinh Van Quang","0912345687","001234567807","2025-09-01","D404"},
                {"Luong Thi Thao","0912345688","001234567808","2025-10-15","D405"},
                {"Vuong Van Tai","0912345689","001234567809","2025-11-01","D406"},
        };
        for (String[] t : tenantData) {
            Room room = roomRepository.findByRoomNo(t[4]).orElseThrow();
            tenantRepository.save(new Tenant(t[0], t[1], t[2], LocalDate.parse(t[3]), room));

            // Tao hoa don thang 7/2026 cho tung phong da thue
            boolean overdue = t[4].equals("A104") || t[4].equals("B203") || t[4].equals("C305");
            LocalDate due = overdue
                    ? LocalDate.of(2026, 7, t[4].equals("B203") ? 16 : (t[4].equals("C305") ? 22 : 20))
                    : LocalDate.of(2026, 7, 5);
            billRepository.save(new Bill(room, "07/2026", room.getPrice(), due,
                    overdue ? Bill.Status.OVERDUE : Bill.Status.PAID));

            // Tao hop dong 2 nam ke tu ngay vao o
            Contract.Status cStatus = t[4].equals("C306") ? Contract.Status.EXPIRING : Contract.Status.ACTIVE;
            LocalDate start = LocalDate.parse(t[3]);
            contractRepository.save(new Contract(room, t[0], start, start.plusYears(2), cStatus));
        }

        System.out.println("=== Da nap du lieu mau: " + roomRepository.count() + " phong, "
                + tenantRepository.count() + " nguoi thue ===");

        seedTenantAccounts();
        seedMaintenanceRequests();
    }

    // Tao san tai khoan ADMIN va 4 tai khoan STAFF (moi nguoi phu trach 1 day A/B/C/D)
    // neu chua co trong CSDL. Doi mat khau ngay sau khi chay thu lan dau de dam bao an toan.
    private void seedStaffAccounts() {
        if (userRepository.findByUsername("admin").isEmpty()) {
            userRepository.save(new User("admin", passwordEncoder.encode("admin123"), "Quan tri vien", Role.ADMIN));
        }
        seedStaff("staff_a", "Nhan vien day A", "A", "0901111001");
        seedStaff("staff_b", "Nhan vien day B", "B", "0901111002");
        seedStaff("staff_c", "Nhan vien day C", "C", "0901111003");
        seedStaff("staff_d", "Nhan vien day D", "D", "0901111004");
    }

    private void seedStaff(String username, String fullName, String block, String phone) {
        if (userRepository.findByUsername(username).isEmpty()) {
            User u = new User(username, passwordEncoder.encode("staff123"), fullName, Role.STAFF);
            u.setManagedBlock(block);
            u.setPhone(phone);
            userRepository.save(u);
        }
    }

    // Tao tai khoan mau cho 2 nguoi thue de demo khu vuc tu quan (TENANT)
    private void seedTenantAccounts() {
        seedTenantAccount("tenant1", "Nguyen Van Long", "A101");
        seedTenantAccount("tenant2", "Phan Van Kien", "C305");
    }

    @Transactional
    private void seedTenantAccount(String username, String tenantFullName, String roomNo) {
        Room room = roomRepository.findByRoomNo(roomNo).orElse(null);
        if (room == null || room.getTenants() == null || room.getTenants().isEmpty()) return;
        Tenant tenant = room.getTenants().stream()
                .filter(t -> t.getFullName().equals(tenantFullName))
                .findFirst()
                .orElse(room.getTenants().get(0));

        // Kiem tra theo TENANT da co tai khoan chua, KHONG kiem tra theo username, vi nguoi dung
        // co the da tu doi ten dang nhap (xem AccountSelfController) - luc do username seed ban dau
        // ("tenant1"...) se khong con ton tai nua nhung tenant do van da co tai khoan roi. Neu chi
        // kiem tra theo username se tao tai khoan moi cho cung mot tenant_id, vi pham UNIQUE KEY.
        if (userRepository.findByTenant_Id(tenant.getId()).isPresent()) return;

        User u = new User(username, passwordEncoder.encode("tenant123"), tenantFullName, Role.TENANT);
        u.setTenant(tenant);
        userRepository.save(u);
    }

    // Vai yeu cau bao tri mau de demo cho ca 2 phia: nguoi thue va nhan vien
    private void seedMaintenanceRequests() {
        if (maintenanceRequestRepository.count() > 0) return;

        roomRepository.findByRoomNo("C305").ifPresent(room -> {
            Tenant tenant = room.getTenants() != null && !room.getTenants().isEmpty() ? room.getTenants().get(0) : null;
            MaintenanceRequest req = new MaintenanceRequest(room, tenant, "Vòi nước trong nhà tắm bị rò rỉ, chảy nước liên tục.");
            maintenanceRequestRepository.save(req);
        });

        roomRepository.findByRoomNo("B203").ifPresent(room -> {
            Tenant tenant = room.getTenants() != null && !room.getTenants().isEmpty() ? room.getTenants().get(0) : null;
            MaintenanceRequest req = new MaintenanceRequest(room, tenant, "Bóng đèn phòng ngủ bị cháy, cần thay mới.");
            req.setStatus(MaintenanceRequest.Status.IN_PROGRESS);
            req.setStaffNote("Đã liên hệ thợ điện, dự kiến thay trong ngày mai.");
            maintenanceRequestRepository.save(req);
        });

        roomRepository.findByRoomNo("A101").ifPresent(room -> {
            Tenant tenant = room.getTenants() != null && !room.getTenants().isEmpty() ? room.getTenants().get(0) : null;
            MaintenanceRequest req = new MaintenanceRequest(room, tenant, "Cửa sổ bị kẹt, khó đóng mở.");
            req.setStatus(MaintenanceRequest.Status.DONE);
            req.setStaffNote("Đã sửa xong, tra dầu bản lề.");
            maintenanceRequestRepository.save(req);
        });
    }
}