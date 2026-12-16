package movie.dto.report;

import movie.domain.Movie;

/**
 * R2: a movie and the number of tickets sold for all its screenings.
 */
public record MovieTickets(Movie movie, int tickets) {
}
