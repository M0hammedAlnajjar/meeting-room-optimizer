package com.cl.meetingroom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoomDTO {

    @NotBlank(message = "Enter a room name.")
    @Size(max = 60, message = "Use up to 60 characters for the room name.")
    private String name;

    @NotNull(message = "Enter the number of seats.")
    @Positive(message = "A room needs at least one seat.")
    private Integer capacity;

    @NotNull(message = "Enter the floor number.")
    private Integer floor;

    private boolean projector;
    private boolean videoConference;
}
