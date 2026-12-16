package movie.repository.db;

import movie.domain.Movie;
import movie.domain.Screening;
import movie.repository.RepositoryException;
import movie.repository.ScreeningRepository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Screenings stored in table proiectii; each screening is read together with
 * its movie (JOIN filme), so the reports can use the movie directly.
 */
public class ScreeningDBRepository implements ScreeningRepository {
    private final String url;
    private final String username;
    private final String password;

    // the common part of all the queries: the screening and its movie
    private static final String SELECT = """
            select p.id, p.data_ora, p.sala, p.pret, p.capacitate, p.locuri_libere,
                   f.id as film_id, f.titlu, f.regizor, f.an, f.durata
            from proiectii p join filme f on f.id = p.film_id
            """;

    public ScreeningDBRepository(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * @param rs - a row of the SELECT above
     * @return the screening (with its movie) from the current row
     * @throws SQLException if a column cannot be read
     */
    private Screening extract(ResultSet rs) throws SQLException {
        Movie movie = new Movie(rs.getString("titlu"), rs.getString("regizor"),
                rs.getInt("an"), rs.getInt("durata"));
        movie.setId(rs.getLong("film_id"));
        Screening s = new Screening(movie, rs.getTimestamp("data_ora").toLocalDateTime(),
                rs.getString("sala"), rs.getDouble("pret"), rs.getInt("capacitate"));
        s.setFreeSeats(rs.getInt("locuri_libere"));
        s.setId(rs.getLong("id"));
        return s;
    }

    /**
     * @param sql    - the query, with "?" placeholders
     * @param params - the values for the placeholders, in order
     * @return the screenings returned by the query
     * @throws RepositoryException if the database cannot be accessed
     */
    private List<Screening> query(String sql, Object... params) {
        List<Screening> screenings = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++)
                ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    screenings.add(extract(rs));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Error while reading the screenings: " + e.getMessage(), e);
        }
        return screenings;
    }

    @Override
    public Optional<Screening> findOne(Long id) {
        if (id == null)
            throw new IllegalArgumentException("id must not be null");
        return query(SELECT + " where p.id = ?", id).stream().findFirst();
    }

    @Override
    public Iterable<Screening> findAll() {
        return query(SELECT + " order by p.data_ora");
    }

    @Override
    public List<Screening> findBetween(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null)
            throw new IllegalArgumentException("from and to must not be null");
        // TODO 4: return the screenings between from and to, filtered in SQL, in chronological order (use query(...))
        return query(
                SELECT + "where p.data_ora between ? and ? order by p.data_ora",
                Timestamp.valueOf(from), Timestamp.valueOf(to)
        );
    }

    @Override
    public List<Screening> findFrom(LocalDateTime from) {
        if (from == null)
            throw new IllegalArgumentException("from must not be null");
        return query(SELECT + " where p.data_ora >= ? order by p.data_ora", Timestamp.valueOf(from));
    }

    @Override
    public Optional<Screening> save(Screening entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must not be null");
        String sql = "insert into proiectii (film_id, data_ora, sala, pret, capacitate, locuri_libere) values (?,?,?,?,?,?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entity.getMovie().getId());
            ps.setTimestamp(2, Timestamp.valueOf(entity.getDateTime()));
            ps.setString(3, entity.getHall());
            ps.setDouble(4, entity.getPrice());
            ps.setInt(5, entity.getCapacity());
            ps.setInt(6, entity.getFreeSeats());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                entity.setId(rs.getLong("id"));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Error while saving the screening: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Screening> delete(Long id) {
        Optional<Screening> found = findOne(id);
        if (found.isEmpty())
            return found;
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement("delete from proiectii where id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Error while deleting the screening: " + e.getMessage(), e);
        }
        return found;
    }

    /**
     * Only the free seats change after a sale, so only locuri_libere is updated.
     *
     * @param entity - the screening with the new number of free seats, must not be null
     * @return Optional.empty() - if the screening is updated,
     * otherwise an Optional with the entity (e.g. the id does not exist)
     * @throws IllegalArgumentException if the given entity is null
     */
    @Override
    public Optional<Screening> update(Screening entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must not be null");
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(
                     "update proiectii set locuri_libere = ? where id = ?")) {
            ps.setInt(1, entity.getFreeSeats());
            ps.setLong(2, entity.getId());
            int nrRows = ps.executeUpdate();
            return nrRows == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Error while updating the screening: " + e.getMessage(), e);
        }
    }
}
