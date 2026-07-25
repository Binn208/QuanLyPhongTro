package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Bill;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.repository.BillRepository;
import com.example.duanqlpt.repository.RoomRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/bills")
public class BillController {

    private final BillRepository billRepository;
    private final RoomRepository roomRepository;

    public BillController(BillRepository billRepository, RoomRepository roomRepository) {
        this.billRepository = billRepository;
        this.roomRepository = roomRepository;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model) {
        var bills = (status == null || status.isBlank())
                ? billRepository.findAll()
                : billRepository.findByStatus(Bill.Status.valueOf(status));
        model.addAttribute("bills", bills);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("today", LocalDate.now());
        return "bills";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("rooms", roomRepository.findAll());
        return "bill-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam Long roomId,
                        @RequestParam String month,
                        @RequestParam Long amount,
                        @RequestParam String dueDate) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        Bill bill = new Bill(room, month, amount, LocalDate.parse(dueDate), Bill.Status.OVERDUE);
        billRepository.save(bill);
        return "redirect:/bills";
    }

    @PostMapping("/{id}/paid")
    public String markPaid(@PathVariable Long id) {
        Bill bill = billRepository.findById(id).orElseThrow();
        bill.setStatus(Bill.Status.PAID);
        billRepository.save(bill);
        return "redirect:/bills";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        billRepository.deleteById(id);
        return "redirect:/bills";
    }
}
