package util.observer;

/**
 * Receives change notifications from an Observable after successful network modifications.
 * Implementations decide which data to reload or display when notified.
 */
@FunctionalInterface
public interface Observer {
    /**
     * Handles a change notification.
     */
    void update();
}
