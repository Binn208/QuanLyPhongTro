package com.example.duanqlpt.controller;

import com.example.duanqlpt.entity.Room;
import com.example.duanqlpt.repository.RoomRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    private final RoomRepository roomRepository;

    public RoomController(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    // Danh sach phong, co the loc theo trang thai: /rooms?status=DA_THUE
    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model) {
        var rooms = (status == null || status.isBlank())
                ? roomRepository.findAll()
                : roomRepository.findAll().stream()
                    .filter(r -> r.getStatus().name().equals(status))
                    .toList();
        model.addAttribute("rooms", rooms);
        model.addAttribute("selectedStatus", status);
        return "rooms";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("room", new Room());
        return "room-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay phong id=" + id));
        model.addAttribute("room", room);
        return "room-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute Room room) {
        roomRepository.save(room);
        return "redirect:/rooms";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        roomRepository.deleteById(id);
        return "redirect:/rooms";
    }
}
