package movie.dto.report;

/**
 * R3: a director and the income (price x tickets sold) of all the screenings of his movies.
 */
public record DirectorIncome(String director, double income) {
}
