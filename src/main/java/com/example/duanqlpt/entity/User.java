package com.example.duanqlpt.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    // Mat khau da duoc ma hoa bang BCrypt, khong bao gio luu plain text
    @Column(nullable = false)
    private String password;

    @Column(name = "full_name")
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.TENANT;

    private boolean enabled = true;

    // Chi dung cho STAFF: day tro duoc phan cong quan ly (vd: "A"). Null neu la ADMIN/TENANT.
    @Column(name = "managed_block", length = 5)
    private String managedBlock;

    // So dien thoai lien he (chu yeu dung cho STAFF/ADMIN de nguoi thue lien he khi can).
    @Column(length = 20)
    private String phone;

    // Chi dung cho TENANT: lien ket toi ho so nguoi thue tuong ung. Null neu la ADMIN/STAFF,
    // hoac neu phong dang bo trong (chua co ai o).
    @OneToOne
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    // Tai khoan "mac dinh" gan CO DINH voi MOT phong tro (moi phong 1 tai khoan, tao san khi tao phong).
    // Khi phong co nguoi thue -> tai khoan duoc mo (enabled=true) va dong bo ten/SDT theo nguoi thue hien tai.
    // Khi phong bo trong -> tai khoan bi khoa (enabled=false) va khong the dang nhap.
    // Null neu la ADMIN/STAFF.
    @OneToOne
    @JoinColumn(name = "room_id")
    private Room room;

    public User() {}

    public User(String username, String password, String fullName, Role role) {
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getManagedBlock() { return managedBlock; }
    public void setManagedBlock(String managedBlock) { this.managedBlock = managedBlock; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }
}
