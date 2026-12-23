package com.cl.meetingroom.dto;

import com.cl.meetingroom.model.Room;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RoomUsageDTO {

    private Room room;
    private long bookedMinutes;
    private double utilization;

    public String getBookedTime() {
        long hours = bookedMinutes / 60;
        long minutes = bookedMinutes % 60;

        if (minutes == 0) {
            return hours + "h";
        }

        if (hours == 0) {
            return minutes + "m";
        }

        return hours + "h " + minutes + "m";
    }
}
