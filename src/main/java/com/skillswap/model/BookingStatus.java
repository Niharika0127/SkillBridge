package com.skillswap.model;

/**
 * Allowed booking statuses and the legal transitions between them.
 * REQUESTED -> CONFIRMED / DECLINED / CANCELLED ;  CONFIRMED -> COMPLETED / CANCELLED
 */
public enum BookingStatus {
    REQUESTED, CONFIRMED, DECLINED, COMPLETED, CANCELLED;

    public boolean canTransitionTo(BookingStatus next) {
        switch (this) {
            case REQUESTED: return next == CONFIRMED || next == DECLINED || next == CANCELLED;
            case CONFIRMED: return next == COMPLETED || next == CANCELLED;
            default:        return false;   // DECLINED, COMPLETED, CANCELLED are final
        }
    }
}
