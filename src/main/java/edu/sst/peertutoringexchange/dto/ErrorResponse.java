package edu.sst.peertutoringexchange.dto;

import java.util.Map;

/** errors maps field or parameter names to messages, and is empty for other kinds of error. */
public record ErrorResponse(int status, String message, String path, Map<String, String> errors) {
}
