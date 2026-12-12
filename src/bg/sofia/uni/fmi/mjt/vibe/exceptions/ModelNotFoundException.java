package bg.sofia.uni.fmi.mjt.vibe.exceptions;

public class ModelNotFoundException extends RuntimeException {
    public ModelNotFoundException() {
        super();
    }

    public ModelNotFoundException(String message) {
        super(message);
    }

    public ModelNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public ModelNotFoundException(Throwable cause) {
        super(cause);
    }
}
