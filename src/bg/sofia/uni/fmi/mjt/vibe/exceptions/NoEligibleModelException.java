package bg.sofia.uni.fmi.mjt.vibe.exceptions;

public class NoEligibleModelException extends RuntimeException {
    public NoEligibleModelException() {
        super();
    }

    public NoEligibleModelException(String message) {
        super(message);
    }

    public NoEligibleModelException(String message, Throwable cause) {
        super(message, cause);
    }

    public NoEligibleModelException(Throwable cause) {
        super(cause);
    }
}
