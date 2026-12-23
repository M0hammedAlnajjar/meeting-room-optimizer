package com.cl.meetingroom.controller;

import com.cl.meetingroom.dto.BookingDTO;
import com.cl.meetingroom.model.Booking;
import com.cl.meetingroom.model.Room;
import com.cl.meetingroom.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Optional;

@Controller
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public String getAll(Model model) {
        model.addAttribute("bookings", bookingService.getAll());
        return "bookings";
    }

    @GetMapping("/new")
    public String showForm(Model model) {
        BookingDTO dto = new BookingDTO();
        dto.setMeetingDate(LocalDate.now());
        model.addAttribute("booking", dto);
        return "booking-form";
    }

    @PostMapping("/recommend")
    public String recommendRoom(
            @Valid @ModelAttribute("booking") BookingDTO dto,
            BindingResult result,
            Model model
    ) {
        if (result.hasErrors()) {
            return "booking-form";
        }

        try {
            Optional<Room> room = bookingService.findBestRoom(dto);

            if (room.isPresent()) {
                model.addAttribute("room", room.get());
            } else {
                model.addAttribute("error", "No available room fits this meeting. Try another time or change the requirements.");
            }
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
        }

        return "booking-form";
    }

    @PostMapping
    public String addBooking(
            @RequestParam Long roomId,
            @Valid @ModelAttribute("booking") BookingDTO dto,
            BindingResult result,
            Model model,
            RedirectAttributes redirect
    ) {
        if (result.hasErrors()) {
            return "booking-form";
        }

        try {
            Booking booking = bookingService.addBooking(roomId, dto);
            redirect.addFlashAttribute("success", booking.getRoom().getName() + " booked for " + booking.getTitle() + ".");
            return "redirect:/bookings";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "booking-form";
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancelBooking(@PathVariable Long id, RedirectAttributes redirect) {
        bookingService.cancelBooking(id);
        redirect.addFlashAttribute("success", "Booking cancelled.");
        return "redirect:/bookings";
    }
}
