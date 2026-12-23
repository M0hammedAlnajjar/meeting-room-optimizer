package com.cl.meetingroom.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class BookingDTO {

    @NotBlank(message = "Enter a meeting title.")
    @Size(max = 100, message = "Use up to 100 characters for the meeting title.")
    private String title;

    @NotBlank(message = "Enter the organizer's name.")
    @Size(max = 80, message = "Use up to 80 characters for the organizer's name.")
    private String organizer;

    @NotNull(message = "Enter the number of attendees.")
    @Positive(message = "A meeting needs at least one attendee.")
    private Integer attendees;

    @NotNull(message = "Choose a meeting date.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate meetingDate;

    @NotNull(message = "Choose a start time.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "Choose an end time.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    private boolean projector;
    private boolean videoConference;
}
