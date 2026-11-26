package util.observer;

/**
 * Publishes network changes to registered Observers
 */
public interface Observable {

    /**
     * Registers an observer to receive future change notifications.
     * @param observer subscriber to register
     */
    void addObserver(Observer observer);

    /**
     * Removes an observer's registration for future change notifications.
     * @param observer subscriber to unregister
     */
    void removeObserver(Observer observer);

    /**
     * Notifies registered observers by calling update
     */
    void notifyObservers();
}
