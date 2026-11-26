package util.observer;

/** Allows observers to subscribe to changes in the network. */
public interface Observable {
    /** Registers an observer. */
    void addObserver(Observer observer);

    /** Unregisters an observer. */
    void removeObserver(Observer observer);

    /** Notifies all registered observers. */
    void notifyObservers();
}
