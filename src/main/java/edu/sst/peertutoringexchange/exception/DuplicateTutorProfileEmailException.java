package edu.sst.peertutoringexchange.exception;

public class DuplicateTutorProfileEmailException extends RuntimeException {

    public DuplicateTutorProfileEmailException(String email) {
        super("Email " + email + " is already used by another tutor profile");
    }
}
