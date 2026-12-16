package movie.dto.report;

/**
 * R4: a hall, the tickets sold and the seats offered in all its screenings.
 */
public record HallOccupancy(String hall, int sold, int capacity) {

    /**
     * @return the percentage of the seats that were sold (0 - 100)
     */
    public double percent() {
        return capacity == 0 ? 0 : 100.0 * sold / capacity;
    }
}
