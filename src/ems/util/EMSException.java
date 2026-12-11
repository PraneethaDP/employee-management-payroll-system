package ems.util;

/**
 * One custom exception for the whole application.
 *
 * Why: instead of the program crashing with a raw stack trace (for example when
 * someone types an invalid email), we throw EMSException with a clear, human
 * readable message. The Swing screens will later catch it and show it in a
 * friendly dialog. Checked exception (extends Exception) because invalid data is
 * something calling code is expected to handle.
 */
public class EMSException extends Exception {

    private static final long serialVersionUID = 1L;

    public EMSException(String message) {
        super(message);
    }

    public EMSException(String message, Throwable cause) {
        super(message, cause);
    }
}
