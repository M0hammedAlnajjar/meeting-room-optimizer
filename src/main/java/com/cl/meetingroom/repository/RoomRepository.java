package com.cl.meetingroom.repository;

import com.cl.meetingroom.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByOrderByCapacityAscNameAsc();
}
