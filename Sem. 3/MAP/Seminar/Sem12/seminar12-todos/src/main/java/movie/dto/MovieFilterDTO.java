package movie.dto;

import java.util.Optional;

/**
 * The filter conditions chosen in the GUI.
 * Optional.empty() = the condition is not used; the present ones are combined with AND
 * (in MovieDBRepository, as a WHERE clause).
 */
public class MovieFilterDTO {

    private Optional<Integer> year = Optional.empty();
    private Optional<Integer> yearAfter = Optional.empty();
    private Optional<String> title = Optional.empty();
    private Optional<String> director = Optional.empty();
    private Optional<Integer> maxDuration = Optional.empty();

    public Optional<Integer> getYear() {
        return year;
    }

    public Optional<Integer> getYearAfter() {
        return yearAfter;
    }

    public Optional<String> getTitle() {
        return title;
    }

    public Optional<String> getDirector() {
        return director;
    }

    public void setYear(Optional<Integer> year) {
        this.year = year;
    }

    public void setYearAfter(Optional<Integer> yearAfter) {
        this.yearAfter = yearAfter;
    }

    public void setTitle(Optional<String> title) {
        this.title = title;
    }

    public void setDirector(Optional<String> director) {
        this.director = director;
    }

    public Optional<Integer> getMaxDuration() { return maxDuration; }

    public void setMaxDuration(Optional<Integer> maxDuration) { this.maxDuration = maxDuration; }

}
