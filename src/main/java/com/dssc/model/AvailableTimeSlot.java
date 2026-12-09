package com.dssc.model;

import java.time.LocalTime;

// Model na kumakatawan sa isang available time range
public class AvailableTimeSlot {

    // Encapsulated fields
    private final LocalTime startTime;
    private final LocalTime endTime;

    // Constructor para ma-set ang start at end time
    public AvailableTimeSlot(LocalTime startTime, LocalTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Kinukuha ang start time
    public LocalTime getStartTime() {
        return startTime;
    }

    // Kinukuha ang end time
    public LocalTime getEndTime() {
        return endTime;
    }

    // I-format ang time range para madaling ipakita sa UI
    @Override
    public String toString() {
        return startTime + " - " + endTime;
    }
}