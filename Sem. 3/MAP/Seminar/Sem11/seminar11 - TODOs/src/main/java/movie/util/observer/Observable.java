package movie.util.observer;

import movie.util.event.Event;

/**
 * Keeps a list of observers and notifies them when something changes (e.g. a service).
 *
 * @param <E> - type of the events
 */
public interface Observable<E extends Event> {

    /**
     * @param observer - the observer to be notified from now on
     */
    void addObserver(Observer<E> observer);

    /**
     * @param observer - the observer that is no longer notified (e.g. its window was closed)
     */
    void removeObserver(Observer<E> observer);

    /**
     * @param event - the event sent to all the observers
     */
    void notifyObservers(E event);
}
