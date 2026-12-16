package movie.repository.factory;

import movie.domain.Movie;
import movie.repository.InMemoryRepository;
import movie.repository.Repository;
import movie.repository.ScreeningRepository;
import movie.repository.db.MovieDBRepository;
import movie.repository.db.ScreeningDBRepository;
import java.util.Map;
import java.util.Properties;
import java.util.function.Supplier;

/**
 * Simple Factory: the only place that knows the concrete repository classes.
 * The type of storage and its parameters are read from the configuration,
 * so changing the storage means changing the configuration, not the code.
 * Seminar 5: the switch is replaced by a map storage type -&gt; Supplier.
 */
public class RepositoryFactory {
    private final Properties props;

    /**
     *
     * @param props - the configuration (repository.type, file.utilizatori,
     *             db.url, db.user, db.password)
     */
    public RepositoryFactory(Properties props) {
        this.props = props;
    }


    public Repository<Long, Movie> createMovieRepository() {
        String value = props.getProperty("repository.type");
        if (value == null)
            throw new IllegalArgumentException("Missing property repository.type");
        RepositoryType type = RepositoryType.valueOf(value.trim().toUpperCase());

        Map<RepositoryType, Supplier<Repository<Long, Movie>>> creatori = Map.of(
                RepositoryType.MEMORY, () -> new InMemoryRepository<>(),
                RepositoryType.DATABASE, () -> new MovieDBRepository(
                        props.getProperty("db.url"),
                        props.getProperty("db.user"),
                        props.getProperty("db.password"))
        );

        Supplier<Repository<Long, Movie>> creator = creatori.get(type);
        if (creator == null)
            throw new IllegalArgumentException("There is no such repo type: " + type);
        return creator.get();
    }

    /**
     * Screenings are stored only in the database (they are read together with their movie).
     *
     * @return the screening repository
     */
    public ScreeningRepository createScreeningRepository() {
        return new ScreeningDBRepository(
                props.getProperty("db.url"),
                props.getProperty("db.user"),
                props.getProperty("db.password"));
    }

}
