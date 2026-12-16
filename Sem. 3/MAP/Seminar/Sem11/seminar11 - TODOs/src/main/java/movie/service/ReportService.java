package movie.service;

import movie.domain.Movie;
import movie.domain.Screening;
import movie.dto.report.DirectorIncome;
import movie.dto.report.HallOccupancy;
import movie.dto.report.MonthCount;
import movie.dto.report.MovieTickets;
import movie.repository.ScreeningRepository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * The reports on screenings, computed with streams; the results are records, not maps.
 * Each report reads the data again, so it always shows the current state.
 */
public class ReportService {
    private final ScreeningRepository repository;

    public ReportService(ScreeningRepository repository) {
        this.repository = repository;
    }

    /**
     * R1: the screenings in a period (filtered in SQL).
     *
     * @param from - the start of the period, must not be null
     * @param to   - the end of the period, must not be null
     * @return the screenings in the period, in chronological order
     * @throws IllegalArgumentException if from or to is null, or from is after to
     */
    public List<Screening> screeningsBetween(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null || from.isAfter(to))
            throw new IllegalArgumentException("Invalid period");
        return repository.findBetween(from, to);
    }

    /**
     * R2: the movies with the most tickets sold; equal values are ordered by title.
     *
     * @param n - how many movies, must be positive
     * @return at most n movies, in descending order of the tickets sold
     * @throws IllegalArgumentException if n is not positive
     */
    public List<MovieTickets> topMovies(int n) {
        if (n <= 0)
            throw new IllegalArgumentException("n must be positive");
        // TODO 5: group the screenings by movie summing the sold tickets, map each entry to MovieTickets,
        //  sort descending by tickets (then by title) and keep the first n

        Map<Movie, Integer> ticketsByMovie = repository.stream()
                .collect(Collectors.groupingBy(Screening::getMovie, Collectors.summingInt(Screening::getSoldTickets)));

        return ticketsByMovie.entrySet().stream()
                .sorted(Map.Entry.<Movie, Integer>comparingByValue().reversed().thenComparing(e -> e.getKey().getTitle()))
                .limit(n)
                .map(e -> new MovieTickets(e.getKey(), e.getValue()))
                .toList();
    }

    /**
     * R3: the income (price x tickets sold) per director, through screening -> movie -> director.
     *
     * @return the directors, in descending order of the income
     */
    public List<DirectorIncome> incomeByDirector() {
        // TODO 6: group the screenings by the director of the movie summing price * sold tickets,
        //  map each entry to DirectorIncome and sort descending by income

        Map<String, Double> statsPerDirector = repository.stream()
                .collect(Collectors.groupingBy(s->s.getMovie().getDirector(),
                        Collectors.summarizingDouble(s->s.getPrice() * s.getSoldTickets())));

        return statsPerDirector.entrySet().stream()
                .sorted(Comparator.comparingDouble(Map.Entry<String, DoubleSummaryStatistics> )

        return List.of();
    }

    /**
     * R4: the tickets sold and the seats offered in each hall (for a PieChart).
     *
     * @return the halls, ordered by name
     */
    public List<HallOccupancy> occupancyByHall() {
        Map<String, List<Screening>> byHall = repository.stream()
                .collect(Collectors.groupingBy(Screening::getHall, TreeMap::new, Collectors.toList()));
        return byHall.entrySet().stream()
                .map(e -> new HallOccupancy(e.getKey(),
                        e.getValue().stream().mapToInt(Screening::getSoldTickets).sum(),
                        e.getValue().stream().mapToInt(Screening::getCapacity).sum()))
                .toList();
    }

    /**
     * R4: the number of screenings in each month (for a BarChart).
     *
     * @return the months in chronological order (TreeMap keeps the keys sorted)
     */
    public List<MonthCount> screeningsPerMonth() {
        // TODO 7: group the screenings by YearMonth into a TreeMap (months in order) counting them,
        //  then map each entry to MonthCount
        return List.of();
    }
}
