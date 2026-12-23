package com.cl.meetingroom.repository;

import com.cl.meetingroom.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByMeetingDateOrderByStartTimeAsc(LocalDate meetingDate);

    List<Booking> findAllByOrderByMeetingDateAscStartTimeAsc();

    List<Booking> findByMeetingDateGreaterThanEqualOrderByMeetingDateAscStartTimeAsc(LocalDate date);

    boolean existsByRoomId(Long roomId);
}
