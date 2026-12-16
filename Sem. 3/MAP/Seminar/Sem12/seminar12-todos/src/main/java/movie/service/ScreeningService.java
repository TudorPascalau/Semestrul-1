package movie.service;

import movie.domain.Screening;
import movie.domain.validators.ValidationException;
import movie.repository.ScreeningRepository;
import movie.util.event.EntityChangeEvent;
import movie.util.event.EntityChangeEventType;
import movie.util.observer.ObservableImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Screening operations (ticket sales); after each sale the observers
 * (all the cashier windows and the reports window) are notified.
 * Seminar 12: a sale takes 3 seconds and runs asynchronously, on the executor of the application.
 */
public class ScreeningService extends ObservableImpl<EntityChangeEvent<Screening>> {
    private static final long SALE_DURATION_MS = 3000;   // the slow ticket server

    private final ScreeningRepository repository;
    private final ExecutorService executor;

    /**
     * @param repository - the screenings
     * @param executor   - the threads on which the sales run (one executor for the whole application)
     */
    public ScreeningService(ScreeningRepository repository, ExecutorService executor) {
        this.repository = repository;
        this.executor = executor;
    }

    /**
     * @return the screenings that have not started yet, in chronological order
     */
    public List<Screening> getUpcoming() {
        return repository.findFrom(LocalDateTime.now());
    }

    /**
     * Sells tickets asynchronously: returns immediately, the sale runs on a thread of the executor.
     *
     * @param screeningId - the id of the screening
     * @param tickets     - the number of tickets, must be positive
     * @return a CompletableFuture completed with the screening after the sale, or completed
     * exceptionally with ValidationException / IllegalArgumentException / RepositoryException
     */
    public CompletableFuture<Screening> sellTicketsAsync(Long screeningId, int tickets) {
        return CompletableFuture.supplyAsync(() -> sellTickets(screeningId, tickets), executor);
    }

    /**
     * Runs on a thread of the executor: read - check - wait (slow server) - write - notify.
     * The observers are notified on this thread, not on the JavaFX thread.
     */
    private Screening sellTickets(Long screeningId, int tickets) {
        if (tickets <= 0)
            throw new ValidationException("The number of tickets must be positive");
        // read
        Screening screening = repository.findOne(screeningId)
                .orElseThrow(() -> new IllegalArgumentException("There is no screening with id " + screeningId));
        // check
        if (tickets > screening.getFreeSeats())
            throw new ValidationException("Only " + screening.getFreeSeats() + " free seats left");

        try {
            Thread.sleep(SALE_DURATION_MS);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Ticket sale interrupted", e);
        }

        // write
        screening.setFreeSeats(screening.getFreeSeats() - tickets);
        repository.update(screening);
        notifyObservers(new EntityChangeEvent<>(EntityChangeEventType.UPDATE, screening));
        return screening;
    }
}
