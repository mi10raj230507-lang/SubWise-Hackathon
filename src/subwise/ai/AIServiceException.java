package subwise.ai;

/**
 * Thrown when the external ILMU AI service cannot be used:
 * missing API key, no internet connection, or a failed API request.
 * The GUI catches this and shows a fallback message; the rest of
 * SubWise keeps working without the external AI.
 */
public class AIServiceException extends Exception {

    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
