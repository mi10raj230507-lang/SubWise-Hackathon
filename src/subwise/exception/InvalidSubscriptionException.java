package subwise.exception;

/**
 * Thrown when subscription data is invalid
 * (empty name, cost not greater than zero, or invalid billing type).
 */
public class InvalidSubscriptionException extends Exception {

    public InvalidSubscriptionException(String message) {
        super(message);
    }
}
