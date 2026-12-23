package com.cl.meetingroom.controller;

import com.cl.meetingroom.model.Booking;
import com.cl.meetingroom.model.Room;
import com.cl.meetingroom.service.BookingService;
import com.cl.meetingroom.service.RoomService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final RoomService roomService;
    private final BookingService bookingService;

    public ApiController(
            RoomService roomService,
            BookingService bookingService
    ) {
        this.roomService = roomService;
        this.bookingService = bookingService;
    }

    @GetMapping("/rooms")
    public List<Room> getAllRooms() {
        return roomService.getAll();
    }

    @GetMapping("/bookings")
    public List<Booking> getAllBookings() {
        return bookingService.getAll();
    }
}
