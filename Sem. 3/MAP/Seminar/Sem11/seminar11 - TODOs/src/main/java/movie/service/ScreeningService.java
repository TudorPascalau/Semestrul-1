package movie.service;

import movie.domain.Screening;
import movie.domain.validators.ValidationException;
import movie.repository.ScreeningRepository;
import movie.util.event.EntityChangeEvent;
import movie.util.event.EntityChangeEventType;
import movie.util.observer.ObservableImpl;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Screening operations (ticket sales); after each sale the observers
 * (all the cashier windows and the reports window) are notified.
 */
public class ScreeningService extends ObservableImpl<EntityChangeEvent<Screening>> {
    private final ScreeningRepository repository;

    public ScreeningService(ScreeningRepository repository) {
        this.repository = repository;
    }

    /**
     * @return the screenings that have not started yet, in chronological order
     */
    public List<Screening> getUpcoming() {
        return repository.findFrom(LocalDateTime.now());
    }

    /**
     * Sells tickets for a screening and notifies the observers with an UPDATE event.
     * The observers can check isSoldOut() on the screening from the event.
     *
     * @param screeningId - the id of the screening
     * @param tickets     - the number of tickets, must be positive
     * @return the screening after the sale
     * @throws ValidationException      if tickets is not positive or there are not enough free seats
     * @throws IllegalArgumentException if there is no screening with the given id
     */
    public Screening sellTickets(Long screeningId, int tickets) {
        if (tickets <= 0)
            throw new ValidationException("The number of tickets must be positive");
        // read again from the database: another cashier may have sold seats meanwhile
        Screening screening = repository.findOne(screeningId)
                .orElseThrow(() -> new IllegalArgumentException("There is no screening with id " + screeningId));
        if (tickets > screening.getFreeSeats())
            throw new ValidationException("Only " + screening.getFreeSeats() + " free seats left");

        int nr = screening.getFreeSeats();
        screening.setFreeSeats(nr - tickets);
        repository.update(screening);

        notifyObservers(new EntityChangeEvent<>(EntityChangeEventType.UPDATE, screening));
        return screening;
    }
}
