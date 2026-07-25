package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Contract;
import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.repository.ContractRepository;
import com.example.duanqlpt.repository.RoomRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/contracts")
public class ContractController {

    private final ContractRepository contractRepository;
    private final RoomRepository roomRepository;

    public ContractController(ContractRepository contractRepository, RoomRepository roomRepository) {
        this.contractRepository = contractRepository;
        this.roomRepository = roomRepository;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("contracts", contractRepository.findAll());
        return "contracts";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("rooms", roomRepository.findAll());
        return "contract-form";
    }

    @PostMapping("/save")
    public String save(@RequestParam Long roomId,
                        @RequestParam String tenantName,
                        @RequestParam String startDate,
                        @RequestParam String endDate) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        Contract contract = new Contract(room, tenantName, LocalDate.parse(startDate),
                LocalDate.parse(endDate), Contract.Status.ACTIVE);
        contractRepository.save(contract);
        return "redirect:/contracts";
    }

    @PostMapping("/{id}/renew")
    public String renew(@PathVariable Long id) {
        Contract c = contractRepository.findById(id).orElseThrow();
        c.setEndDate(c.getEndDate().plusYears(1));
        c.setStatus(Contract.Status.ACTIVE);
        contractRepository.save(c);
        return "redirect:/contracts";
    }

    @PostMapping("/{id}/end")
    public String end(@PathVariable Long id) {
        Contract c = contractRepository.findById(id).orElseThrow();
        c.setStatus(Contract.Status.ENDED);
        contractRepository.save(c);

        Room room = c.getRoom();
        room.setStatus(Room.Status.TRONG);
        roomRepository.save(room);

        return "redirect:/contracts";
    }
}
