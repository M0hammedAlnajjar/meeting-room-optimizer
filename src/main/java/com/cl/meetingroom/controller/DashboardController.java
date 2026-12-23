package com.cl.meetingroom.controller;

import com.cl.meetingroom.model.Booking;
import com.cl.meetingroom.service.BookingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.List;

@Controller
public class DashboardController {

    private final BookingService bookingService;

    public DashboardController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        List<Booking> bookings = bookingService.getByDate(today);

        model.addAttribute("today", today);
        model.addAttribute("bookings", bookings);
        model.addAttribute("usage", bookingService.getRoomUsage(bookings));

        return "dashboard";
    }
}
