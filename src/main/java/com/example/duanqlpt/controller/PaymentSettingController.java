package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.PaymentSetting;
import com.example.duanqlpt.repository.PaymentSettingRepository;
import com.example.duanqlpt.service.FileStorageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

// ADMIN cau hinh anh QR chuyen khoan + thong tin ngan hang chung cho toan nha tro.
// Thong tin nay duoc hien thi cho nguoi thue tai muc "Thanh toan hoa don" (xem BillController/bill-detail.html)
// de ho biet chuyen khoan vao dau truoc khi tai anh chung tu len.
@Controller
@RequestMapping("/payment-settings")
public class PaymentSettingController {

    private static final String UPLOAD_SUBDIR = "qr";
    private static final Long SETTING_ID = 1L;

    private final PaymentSettingRepository paymentSettingRepository;
    private final FileStorageService fileStorageService;

    public PaymentSettingController(PaymentSettingRepository paymentSettingRepository,
                                     FileStorageService fileStorageService) {
        this.paymentSettingRepository = paymentSettingRepository;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public String view(Model model) {
        model.addAttribute("setting", currentSetting());
        return "payment-settings";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) String bankName,
                        @RequestParam(required = false) String accountNumber,
                        @RequestParam(required = false) String accountHolder,
                        @RequestParam(required = false) String note,
                        @RequestParam(required = false) MultipartFile qrImage) {
        PaymentSetting setting = currentSetting();
        setting.setBankName(blankToNull(bankName));
        setting.setAccountNumber(blankToNull(accountNumber));
        setting.setAccountHolder(blankToNull(accountHolder));
        setting.setNote(blankToNull(note));

        String storedQr = fileStorageService.storeImage(qrImage, UPLOAD_SUBDIR);
        if (storedQr != null) {
            setting.setQrImagePath(storedQr);
        }
        paymentSettingRepository.save(setting);
        return "redirect:/payment-settings";
    }

    private PaymentSetting currentSetting() {
        return paymentSettingRepository.findById(SETTING_ID).orElseGet(() -> {
            PaymentSetting s = new PaymentSetting();
            s.setId(SETTING_ID);
            return s;
        });
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
