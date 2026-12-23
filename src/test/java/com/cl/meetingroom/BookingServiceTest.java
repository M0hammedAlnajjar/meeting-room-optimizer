package com.cl.meetingroom;

import com.cl.meetingroom.dto.BookingDTO;
import com.cl.meetingroom.dto.RoomUsageDTO;
import com.cl.meetingroom.dto.TimeSlotDTO;
import com.cl.meetingroom.model.Booking;
import com.cl.meetingroom.model.Room;
import com.cl.meetingroom.repository.BookingRepository;
import com.cl.meetingroom.service.BookingService;
import com.cl.meetingroom.service.RoomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookingServiceTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private BookingRepository bookingRepository;

    private BookingDTO meeting;
    private Room beta;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        meeting = new BookingDTO();
        meeting.setTitle("Sprint planning");
        meeting.setOrganizer("Team lead");
        meeting.setAttendees(6);
        meeting.setMeetingDate(LocalDate.of(2026, 12, 23));
        meeting.setStartTime(LocalTime.of(10, 0));
        meeting.setEndTime(LocalTime.of(11, 0));
        meeting.setProjector(true);
        beta = bookingService.findBestRoom(meeting).orElseThrow();
    }

    @Test
    void recommendsBetaThenGammaAndReleasesBetaAfterCancellation() {
        assertEquals("Beta", beta.getName());
        Booking booking = bookingService.addBooking(beta.getId(), meeting);

        assertEquals("Gamma", bookingService.findBestRoom(meeting).orElseThrow().getName());
        assertThrows(IllegalArgumentException.class, () -> roomService.deleteRoom(beta.getId()));

        bookingService.cancelBooking(booking.getId());
        assertEquals("Beta", bookingService.findBestRoom(meeting).orElseThrow().getName());
    }

    @ParameterizedTest
    @CsvSource({"09:30,10:01", "10:59,11:30", "10:15,10:45", "09:00,12:00", "10:00,11:00"})
    void rejectsAnyOverlapInTheSameRoom(String start, String end) {
        bookingService.addBooking(beta.getId(), meeting);
        setTimes(start, end);
        assertThrows(IllegalArgumentException.class, () -> bookingService.addBooking(beta.getId(), meeting));
        assertEquals(1, bookingRepository.count());
    }

    @ParameterizedTest
    @CsvSource({"09:00,10:00", "11:00,12:00", "08:00,08:15", "14:00,18:00"})
    void acceptsAdjacentSlotsAndExactLimits(String start, String end) {
        bookingService.addBooking(beta.getId(), meeting);
        setTimes(start, end);
        assertEquals("Beta", bookingService.findBestRoom(meeting).orElseThrow().getName());
        bookingService.addBooking(beta.getId(), meeting);
        assertEquals(2, bookingRepository.count());
    }

    @ParameterizedTest
    @CsvSource({"07:59,09:00", "17:30,18:01", "11:00,10:00", "10:00,10:00", "10:00,10:14", "10:00,14:01"})
    void rejectsInvalidTimesBeforeRecommendingOrSaving(String start, String end) {
        setTimes(start, end);
        assertThrows(IllegalArgumentException.class, () -> bookingService.findBestRoom(meeting));
        assertThrows(IllegalArgumentException.class, () -> bookingService.addBooking(beta.getId(), meeting));
    }

    @Test
    void checksCapacityAndEquipmentAgainAtConfirmation() {
        meeting.setAttendees(0);
        assertThrows(IllegalArgumentException.class, () -> bookingService.addBooking(beta.getId(), meeting));

        meeting.setAttendees(9);
        assertThrows(IllegalArgumentException.class, () -> bookingService.addBooking(beta.getId(), meeting));

        meeting.setAttendees(3);
        meeting.setProjector(false);
        assertEquals("Alpha", bookingService.findBestRoom(meeting).orElseThrow().getName());

        meeting.setVideoConference(true);
        assertEquals("Gamma", bookingService.findBestRoom(meeting).orElseThrow().getName());
        assertThrows(IllegalArgumentException.class, () -> bookingService.addBooking(beta.getId(), meeting));

        meeting.setAttendees(21);
        assertTrue(bookingService.findBestRoom(meeting).isEmpty());
    }

    @Test
    void calculatesUsageByRoomAndDateWithFractionalHours() {
        LocalDate date = meeting.getMeetingDate();
        bookingService.addBooking(beta.getId(), meeting);
        setTimes("11:00", "11:15");
        bookingService.addBooking(beta.getId(), meeting);

        meeting.setMeetingDate(date.plusDays(1));
        bookingService.addBooking(beta.getId(), meeting);

        List<RoomUsageDTO> usage = bookingService.getRoomUsage(bookingService.getByDate(date));
        assertEquals(4, usage.size());
        for (RoomUsageDTO item : usage) {
            if (item.getRoom().getId().equals(beta.getId())) {
                assertEquals(75, item.getBookedMinutes());
                assertEquals(12.5, item.getUtilization());
            } else {
                assertEquals(0, item.getUtilization());
            }
        }
    }

    @Test
    void suggestsTheFirstGapIncludingNonQuarterHourTimes() {
        bookingService.addBooking(beta.getId(), meeting);

        Room gamma = bookingService.findBestRoom(meeting).orElseThrow();
        setTimes("10:00", "10:37");
        bookingService.addBooking(gamma.getId(), meeting);

        setTimes("10:00", "11:00");
        Room delta = bookingService.findBestRoom(meeting).orElseThrow();
        bookingService.addBooking(delta.getId(), meeting);
        assertTrue(bookingService.findBestRoom(meeting).isEmpty());

        TimeSlotDTO slot = bookingService.findNextSlot(meeting).orElseThrow();
        assertEquals("Gamma", slot.getRoom().getName());
        assertEquals(LocalTime.of(10, 37), slot.getStart().toLocalTime());
        assertEquals(LocalTime.of(11, 37), slot.getEnd().toLocalTime());
    }

    @Test
    void checksTomorrowIfTheWholeMeetingCannotFitBeforeClosing() {
        meeting.setAttendees(20);
        LocalDate date = meeting.getMeetingDate();
        setTimes("16:00", "18:00");
        Room delta = bookingService.findBestRoom(meeting).orElseThrow();
        bookingService.addBooking(delta.getId(), meeting);

        meeting.setMeetingDate(date.plusDays(1));
        setTimes("08:00", "09:00");
        bookingService.addBooking(delta.getId(), meeting);

        meeting.setMeetingDate(date);
        setTimes("16:00", "18:00");
        TimeSlotDTO slot = bookingService.findNextSlot(meeting).orElseThrow();
        assertEquals(date.plusDays(1).atTime(9, 0), slot.getStart());
        assertEquals(date.plusDays(1).atTime(11, 0), slot.getEnd());

        meeting.setAttendees(21);
        assertTrue(bookingService.findNextSlot(meeting).isEmpty());
    }

    @Test
    void onlyOneSimultaneousConfirmationCanSucceed() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);

        Callable<Boolean> confirm = () -> {
            start.await(5, TimeUnit.SECONDS);
            try {
                bookingService.addBooking(beta.getId(), meeting);
                return true;
            } catch (IllegalArgumentException ex) {
                assertTrue(ex.getMessage().contains("already booked"));
                return false;
            }
        };

        try {
            Future<Boolean> first = executor.submit(confirm);
            Future<Boolean> second = executor.submit(confirm);
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, bookingRepository.count());
        } finally {
            executor.shutdownNow();
        }
    }

    private void setTimes(String start, String end) {
        meeting.setStartTime(LocalTime.parse(start));
        meeting.setEndTime(LocalTime.parse(end));
    }
}
