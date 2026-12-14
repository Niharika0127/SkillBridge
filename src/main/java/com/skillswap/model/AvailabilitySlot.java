
package com.skillswap.model;

import java.time.LocalDateTime;

public class AvailabilitySlot {
    private final int id, teacherId;
    private final LocalDateTime startAt, endAt;
    private final boolean available;

    public AvailabilitySlot(int id, int teacherId, LocalDateTime startAt, LocalDateTime endAt, boolean available) {
        this.id = id;
        this.teacherId = teacherId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.available = available;
    }

    public int getId() {
        return id;
    }

    public int getTeacherId() {
        return teacherId;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public boolean isAvailable() {
        return available;
    }

    public String toString() {
        return "#" + id + " Teacher:" + teacherId + " " + startAt + " - " + endAt + " Available:" + available;
    }
}
