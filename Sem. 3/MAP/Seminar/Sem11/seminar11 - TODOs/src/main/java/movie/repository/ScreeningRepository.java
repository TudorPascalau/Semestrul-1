package movie.repository;

import movie.domain.Screening;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for screenings; the filtering by date is done in SQL.
 */
public interface ScreeningRepository extends Repository<Long, Screening> {

    /**
     * @param from - the start of the period (inclusive), must not be null
     * @param to   - the end of the period (inclusive), must not be null
     * @return the screenings in the given period, in chronological order
     * @throws IllegalArgumentException if from or to is null
     */
    List<Screening> findBetween(LocalDateTime from, LocalDateTime to);

    /**
     * @param from - the moment from which the screenings are returned, must not be null
     * @return the screenings that start at or after the given moment, in chronological order
     * @throws IllegalArgumentException if from is null
     */
    List<Screening> findFrom(LocalDateTime from);
}
