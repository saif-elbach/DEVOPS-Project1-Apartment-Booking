package com.unibz.booking.exception;

/** Raised when a request conflicts with the current state (e.g. overlapping booking). Mapped to 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
