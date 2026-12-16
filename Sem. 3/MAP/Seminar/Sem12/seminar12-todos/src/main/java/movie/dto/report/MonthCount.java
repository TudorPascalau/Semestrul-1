package movie.dto.report;

import java.time.YearMonth;

/**
 * R4: a month and the number of screenings in that month.
 */
public record MonthCount(YearMonth month, long screenings) {
}
