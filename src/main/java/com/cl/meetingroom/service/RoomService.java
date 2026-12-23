package com.cl.meetingroom.service;

import com.cl.meetingroom.dto.RoomDTO;
import com.cl.meetingroom.model.Room;
import com.cl.meetingroom.repository.BookingRepository;
import com.cl.meetingroom.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public RoomService(
            RoomRepository roomRepository,
            BookingRepository bookingRepository
    ) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Room> getAll() {
        return roomRepository.findAllByOrderByCapacityAscNameAsc();
    }

    public Room addRoom(RoomDTO dto) {
        String name = dto.getName().strip();

        if (roomRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("This room name is already in use.");
        }

        Room room = new Room();
        room.setName(name);
        room.setCapacity(dto.getCapacity());
        room.setFloor(dto.getFloor());
        room.setProjector(dto.isProjector());
        room.setVideoConference(dto.isVideoConference());

        return roomRepository.save(room);
    }

    @Transactional
    public void deleteRoom(Long id) {
        Room room = roomRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Room not found."));

        if (bookingRepository.existsByRoomId(id)) {
            throw new IllegalArgumentException("Cancel the bookings for " + room.getName() + " before deleting it.");
        }

        roomRepository.delete(room);
    }
}
