package com.example.duanqlpt.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Ma hoa mat khau bang BCrypt, khong bao gio luu / so sanh plain text
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Tai nguyen tinh + trang login: ai cung vao duoc
                        .requestMatchers("/login", "/css/**", "/js/**", "/images/**", "/webjars/**").permitAll()

                        // Khu vuc tu quan cua nguoi thue (TENANT): xem phong / hop dong / hoa don cua chinh minh
                        .requestMatchers("/my-room/**").hasRole("TENANT")

                        // Nguoi dung tu cap nhat thong tin tai khoan cua chinh minh (ten dang nhap, ho ten, SDT, doi mat khau)
                        .requestMatchers("/my-account/**").hasAnyRole("TENANT", "ADMIN")

                        // ADMIN quan ly tai khoan dang nhap cua nguoi thue (tao / sua / khoa / xoa)
                        .requestMatchers("/admin/accounts/**").hasRole("ADMIN")

                        // Xem chi tiet hoa don (modal): TENANT xem hoa don cua minh, ADMIN/STAFF xem hoa don quan ly
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/bills/*/detail").hasAnyRole("ADMIN", "STAFF", "TENANT")

                        // Yeu cau bao tri: TENANT tao va xem yeu cau cua minh; STAFF/ADMIN xem va cap nhat trang thai
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/maintenance/*/status").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/maintenance/save").hasAnyRole("ADMIN", "STAFF", "TENANT")
                        .requestMatchers("/maintenance/**").hasAnyRole("ADMIN", "STAFF", "TENANT")

                        // Nguoi thue tu bao "da chuyen khoan" cho hoa don cua chinh minh
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/bills/*/report-paid").hasRole("TENANT")
                        // STAFF (quan ly day) va ADMIN duoc xac nhan da thu tien va doi trang thai phong
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/bills/*/paid").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/rooms/*/status").hasAnyRole("ADMIN", "STAFF")

                        // Cac thao tac ghi du lieu con lai (them/sua/xoa phong, nguoi thue, hop dong...) chi ADMIN
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/**").hasRole("ADMIN")

                        // Khu vuc quan ly (xem danh sach phong / nguoi thue / hop dong / hoa don) - ADMIN va STAFF
                        .requestMatchers("/rooms/**", "/tenants/**", "/contracts/**", "/bills/**").hasAnyRole("ADMIN", "STAFF")

                        // Con lai (trang tong quan...) chi can dang nhap la duoc, moi vai tro
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .permitAll()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                );

        return http.build();
    }
}