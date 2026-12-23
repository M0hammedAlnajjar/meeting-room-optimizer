package com.cl.meetingroom.controller;

import com.cl.meetingroom.dto.RoomDTO;
import com.cl.meetingroom.model.Room;
import com.cl.meetingroom.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public String getAll(@ModelAttribute("room") RoomDTO dto, Model model) {
        model.addAttribute("rooms", roomService.getAll());
        return "rooms";
    }

    @PostMapping
    public String addRoom(
            @Valid @ModelAttribute("room") RoomDTO dto,
            BindingResult result,
            Model model,
            RedirectAttributes redirect
    ) {
        if (!result.hasErrors()) {
            try {
                Room room = roomService.addRoom(dto);
                redirect.addFlashAttribute("success", room.getName() + " added.");
                return "redirect:/rooms";
            } catch (IllegalArgumentException ex) {
                result.rejectValue("name", "duplicate", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                result.rejectValue("name", "duplicate", "This room name is already in use.");
            }
        }

        return getAll(dto, model);
    }

    @PostMapping("/{id}/delete")
    public String deleteRoom(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            roomService.deleteRoom(id);
            redirect.addFlashAttribute("success", "Room deleted.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }

        return "redirect:/rooms";
    }
}
