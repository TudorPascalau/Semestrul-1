package movie.util.observer;

import movie.util.event.Event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The observer list written once; a service extends this class
 * and only calls notifyObservers(...) after each change.
 *
 * @param <E> - type of the events
 */
public class ObservableImpl<E extends Event> implements Observable<E> {
    // Seminar 12: notifyObservers runs on a thread of the executor, while a window may be closed
    // (removeObserver) on the JavaFX thread at the same time -> a thread-safe list
    private final List<Observer<E>> observers = new CopyOnWriteArrayList<>();

    @Override
    public void addObserver(Observer<E> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<E> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(E event) {
        observers.forEach(o -> o.update(event));
    }
}
