package com.cdran.ai;

/** AI provider failed (timeout, bad response, quota). ChatbotService turns this into a friendly message. */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    public AiServiceException(String message) {
        super(message);
    }
}
