package com.cl.meetingroom.service;

import com.cl.meetingroom.dto.BookingDTO;
import com.cl.meetingroom.dto.RoomUsageDTO;
import com.cl.meetingroom.dto.TimeSlotDTO;
import com.cl.meetingroom.model.Booking;
import com.cl.meetingroom.model.Room;
import com.cl.meetingroom.repository.BookingRepository;
import com.cl.meetingroom.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    private static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSING_TIME = LocalTime.of(18, 0);

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;

    public BookingService(
            BookingRepository bookingRepository,
            RoomRepository roomRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
    }

    public List<Booking> getAll() {
        return bookingRepository.findAllByOrderByMeetingDateAscStartTimeAsc();
    }

    public List<Booking> getByDate(LocalDate date) {
        return bookingRepository.findByMeetingDateOrderByStartTimeAsc(date);
    }

    public Optional<Room> findBestRoom(BookingDTO dto) {
        validateMeeting(dto);

        List<Room> rooms = roomRepository.findAllByOrderByCapacityAscNameAsc();
        List<Booking> bookings = getByDate(dto.getMeetingDate());

        // Rooms are ordered by capacity, so the first available match wastes the fewest seats.
        for (Room room : rooms) {
            if (isSuitable(room, dto) && !hasConflict(room, dto, bookings)) {
                return Optional.of(room);
            }
        }

        return Optional.empty();
    }

    public Optional<TimeSlotDTO> findNextSlot(BookingDTO dto) {
        validateMeeting(dto);

        Duration duration = Duration.between(dto.getStartTime(), dto.getEndTime());
        LocalDateTime requestedStart = dto.getMeetingDate().atTime(dto.getStartTime());
        List<Booking> bookings = bookingRepository
                .findByMeetingDateGreaterThanEqualOrderByMeetingDateAscStartTimeAsc(dto.getMeetingDate());

        TimeSlotDTO earliest = null;
        for (Room room : roomRepository.findAllByOrderByCapacityAscNameAsc()) {
            if (!isSuitable(room, dto)) {
                continue;
            }

            LocalDateTime start = firstFreeStart(room, requestedStart, duration, bookings);

            // At equal start times, keep the smaller room found first.
            if (earliest == null || start.isBefore(earliest.getStart())) {
                earliest = new TimeSlotDTO(room, start, start.plus(duration));
            }
        }

        return Optional.ofNullable(earliest);
    }

    private LocalDateTime firstFreeStart(
            Room room,
            LocalDateTime start,
            Duration duration,
            List<Booking> bookings
    ) {
        for (Booking booking : bookings) {
            if (!room.getId().equals(booking.getRoom().getId())) {
                continue;
            }

            LocalDateTime bookedStart = booking.getMeetingDate().atTime(booking.getStartTime());
            LocalDateTime bookedEnd = booking.getMeetingDate().atTime(booking.getEndTime());

            if (!start.plus(duration).isAfter(bookedStart)) {
                break;
            }

            if (bookedEnd.isAfter(start)) {
                start = bookedEnd;
                if (start.plus(duration).toLocalTime().isAfter(CLOSING_TIME)) {
                    start = start.toLocalDate().plusDays(1).atTime(OPENING_TIME);
                }
            }
        }

        return start;
    }

    @Transactional
    public Booking addBooking(Long roomId, BookingDTO dto) {
        validateMeeting(dto);

        // Keep this room locked until the conflict check and the insert both finish.
        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room no longer exists. Find another room."));

        if (!isSuitable(room, dto)) {
            throw new IllegalArgumentException("The room does not meet the capacity or equipment requirements.");
        }

        if (hasConflict(room, dto, getByDate(dto.getMeetingDate()))) {
            throw new IllegalArgumentException(room.getName() + " is already booked at this time. Find another room.");
        }

        Booking booking = new Booking();
        booking.setTitle(dto.getTitle().strip());
        booking.setOrganizer(dto.getOrganizer().strip());
        booking.setAttendees(dto.getAttendees());
        booking.setMeetingDate(dto.getMeetingDate());
        booking.setStartTime(dto.getStartTime());
        booking.setEndTime(dto.getEndTime());
        booking.setProjector(dto.isProjector());
        booking.setVideoConference(dto.isVideoConference());
        booking.setRoom(room);

        return bookingRepository.save(booking);
    }

    public void cancelBooking(Long id) {
        bookingRepository.deleteById(id);
    }

    public List<RoomUsageDTO> getRoomUsage(List<Booking> bookings) {
        long workingMinutes = Duration.between(OPENING_TIME, CLOSING_TIME).toMinutes();
        List<RoomUsageDTO> usage = new ArrayList<>();

        for (Room room : roomRepository.findAllByOrderByCapacityAscNameAsc()) {
            long bookedMinutes = 0;

            for (Booking booking : bookings) {
                if (booking.getRoom().getId().equals(room.getId())) {
                    bookedMinutes += Duration.between(booking.getStartTime(), booking.getEndTime()).toMinutes();
                }
            }

            double percentage = bookedMinutes * 100.0 / workingMinutes;
            usage.add(new RoomUsageDTO(room, bookedMinutes, Math.round(percentage * 10) / 10.0));
        }

        return usage;
    }

    private void validateMeeting(BookingDTO dto) {
        LocalTime start = dto.getStartTime();
        LocalTime end = dto.getEndTime();

        if (dto.getAttendees() < 1) {
            throw new IllegalArgumentException("A meeting needs at least one attendee.");
        }

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }

        if (start.isBefore(OPENING_TIME) || end.isAfter(CLOSING_TIME)) {
            throw new IllegalArgumentException("Choose a time between 08:00 and 18:00.");
        }

        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 15 || minutes > 240) {
            throw new IllegalArgumentException("Meetings must last between 15 minutes and 4 hours.");
        }
    }

    private boolean isSuitable(Room room, BookingDTO dto) {
        return room.getCapacity() >= dto.getAttendees()
                && (!dto.isProjector() || room.isProjector())
                && (!dto.isVideoConference() || room.isVideoConference());
    }

    private boolean hasConflict(Room room, BookingDTO dto, List<Booking> bookings) {
        for (Booking booking : bookings) {
            if (room.getId().equals(booking.getRoom().getId())
                    && dto.getStartTime().isBefore(booking.getEndTime())
                    && dto.getEndTime().isAfter(booking.getStartTime())) {
                return true;
            }
        }

        return false;
    }
}
