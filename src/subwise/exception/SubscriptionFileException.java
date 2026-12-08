package subwise.exception;

/**
 * Thrown when saving to or loading from the subscriptions text file fails.
 */
public class SubscriptionFileException extends Exception {

    public SubscriptionFileException(String message) {
        super(message);
    }

    public SubscriptionFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
