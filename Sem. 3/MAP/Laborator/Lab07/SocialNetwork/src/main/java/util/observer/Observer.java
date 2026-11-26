package util.observer;

/** Receives notifications after successful changes to the network. */
@FunctionalInterface
public interface Observer {
    /** Refreshes the observer's view of the network. */
    void update();
}
