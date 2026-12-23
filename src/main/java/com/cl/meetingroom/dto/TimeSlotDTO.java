package com.cl.meetingroom.dto;

import com.cl.meetingroom.model.Room;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class TimeSlotDTO {

    private Room room;
    private LocalDateTime start;
    private LocalDateTime end;
}
