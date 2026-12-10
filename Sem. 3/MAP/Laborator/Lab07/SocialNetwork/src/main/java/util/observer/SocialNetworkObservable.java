package util.observer;

import java.util.ArrayList;
import java.util.List;

public class SocialNetworkObservable implements Observable {
    private final List<Observer> observers = new ArrayList<>();

    /**
     * Registers a subscriber for future network changes.
     * @param observer subscriber to notify after a successful change
     */
    @Override
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    /**
     * Removes the first registration of the given subscriber, if present.
     * @param observer subscriber to unregister
     */
    @Override
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    /**
     * Calls {@link Observer#update()} synchronously on a snapshot of the subscriber list.
     * Registrations added or removed during notification take effect on subsequent calls.
     */
    @Override
    public void notifyObservers() {
        for (Observer observer : List.copyOf(observers)) {
            observer.update();
        }
    }
}
