package edu.sst.peertutoringexchange.exception;

public class TutoringOfferNotFoundException extends RuntimeException {

    public TutoringOfferNotFoundException(Long id) {
        super("Tutoring offer not found with id " + id);
    }
}
