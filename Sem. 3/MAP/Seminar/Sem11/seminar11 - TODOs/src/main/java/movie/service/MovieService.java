package movie.service;

import movie.domain.Movie;
import movie.domain.validators.Validator;
import movie.dto.MovieFilterDTO;
import movie.repository.MovieRepository;
import movie.util.Page;
import movie.util.Pageable;
import movie.util.Sort;
import movie.util.event.EntityChangeEvent;
import movie.util.event.EntityChangeEventType;
import movie.util.observer.ObservableImpl;

import java.util.List;

/**
 * Movie operations; after each change the observers (the windows) are notified.
 */
public class MovieService extends ObservableImpl<EntityChangeEvent<Movie>> {
    private final MovieRepository repository;
    private final Validator<Movie> validator;

    public MovieService(MovieRepository repository, Validator<Movie> validator) {
        this.repository = repository;
        this.validator = validator;
    }

    public Page<Movie> findAllOnPage(int pageNumber, int pageSize) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize));
    }

    public Page<Movie> findAllOnPage(int pageNumber, int pageSize, Sort sort) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize), sort);
    }

    /**
     * @param sort   - the order; null = by id
     * @param filter - the conditions the movies must satisfy (combined with AND)
     * @return the requested page of the movies that satisfy the filter
     */
    public Page<Movie> findAllOnPage(int pageNumber, int pageSize, Sort sort, MovieFilterDTO filter) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize), sort, filter);
    }

    /**
     * @return the distinct years of the movies, ascending
     */
    public List<Integer> getYears() {
        return repository.getYears();
    }

    /**
     * @throws movie.domain.validators.ValidationException if the movie is not valid
     */
    public Movie addMovie(String title, String director, int year, int duration) {
        Movie movie = new Movie(title, director, year, duration);
        validator.validate(movie);
        repository.save(movie);
        notifyObservers(new EntityChangeEvent<>(EntityChangeEventType.ADD, movie));
        return movie;
    }

    /**
     * @throws movie.domain.validators.ValidationException if the new data is not valid
     * @throws IllegalArgumentException if there is no movie with the given id
     */
    public Movie updateMovie(Long id, String title, String director, int year, int duration) {
        Movie movie = new Movie(title, director, year, duration);
        movie.setId(id);
        validator.validate(movie);
        Movie old = repository.findOne(id)
                .orElseThrow(() -> new IllegalArgumentException("There is no movie with id " + id));
        repository.update(movie);
        notifyObservers(new EntityChangeEvent<>(EntityChangeEventType.UPDATE, movie, old));
        return movie;
    }

    /**
     * @throws IllegalArgumentException if there is no movie with the given id
     */
    public Movie deleteMovie(Long id) {
        Movie deleted = repository.delete(id)
                .orElseThrow(() -> new IllegalArgumentException("There is no movie with id " + id));
        notifyObservers(new EntityChangeEvent<>(EntityChangeEventType.DELETE, deleted));
        return deleted;
    }
}
