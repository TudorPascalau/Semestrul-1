package movie.repository;

import movie.domain.Movie;
import movie.dto.MovieFilterDTO;
import movie.util.Page;
import movie.util.Pageable;
import movie.util.Sort;

import java.util.List;

public interface MovieRepository extends PagingRepository<Long, Movie> {
    List<Integer> getYears();

    /**
     * @param pageable - which page and its size
     * @param sort     - the order; null = by id
     * @param filter   - the conditions the movies must satisfy (combined with AND)
     * @return the requested page of the movies that satisfy the filter,
     * together with the total number of such movies
     */
    Page<Movie> findAllOnPage(Pageable pageable, Sort sort, MovieFilterDTO filter);
}
