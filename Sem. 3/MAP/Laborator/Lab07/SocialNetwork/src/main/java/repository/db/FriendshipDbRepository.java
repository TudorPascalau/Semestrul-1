package repository.db;

import domain.Friendship;
import domain.FriendshipId;
import domain.User;
import repository.PagingRepository;
import repository.RepositoryException;
import util.paging.Page;
import util.paging.Pageable;
import validation.Validator;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Stores friendships in PostgreSQL using the participant IDs as a composite key.
 */
public final class FriendshipDbRepository implements PagingRepository<FriendshipId, Friendship> {
    private final Validator<Friendship> validator;
    private final String url;
    private final String user;
    private final String password;

    /**
     * Creates a friendship database repository.
     *
     * @param validator friendship validation strategy
     * @param url database connection URL
     * @param user database username
     * @param password database password
     * @throws IllegalArgumentException if any argument is null
     */
    public FriendshipDbRepository(
            Validator<Friendship> validator, String url, String user, String password) {
        if (validator == null || url == null || user == null || password == null) {
            throw new IllegalArgumentException("Database repository arguments cannot be null");
        }
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Optional<Friendship> findOne(FriendshipId id) {
        if (id == null) {
            throw new IllegalArgumentException("Friendship ID cannot be null");
        }

        String sql = "SELECT id1, id2, friends_from FROM friendships WHERE id1 = ? AND id2 = ?";

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            bindId(statement, 1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if(resultSet.next()) {
                    Friendship friendship = readFriendship(resultSet);
                    return Optional.of(friendship);
                }

                return Optional.empty();

            }
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not find friendship: " + e.getMessage(), e);
        }
    }

    @Override
    public Iterable<Friendship> findAll() {
        String sql = "SELECT id1, id2, friends_from FROM friendships ORDER BY id1, id2";
        List<Friendship> friendships = new ArrayList<>();

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {

            while (rows.next()) {
                friendships.add(readFriendship(rows));
            }

            return friendships;
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not read friendships: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Friendship> save(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Friendship cannot be null");
        }
        validator.validate(entity);

        String sql = """
                INSERT INTO friendships (id1, id2, friends_from)
                VALUES (?, ?, ?)
                ON CONFLICT (id1, id2) DO NOTHING
                """;

        FriendshipId id = entity.getId();

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            bindId(statement, 1, id);
            statement.setObject(3, entity.getFriendsSince());

            if (statement.executeUpdate() == 1) {
                return Optional.empty();
            }
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not save friendship: " + e.getMessage(), e);
        }

        Optional<Friendship> existing = findOne(id);
        if (existing.isEmpty()) {
            throw new RepositoryException("Conflicting friendship disappeared during save: " + id);
        }
        return existing;
    }

    @Override
    public Optional<Friendship> update(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Friendship cannot be null");
        }
        validator.validate(entity);

        String sql = "UPDATE friendships SET friends_from = ? WHERE id1 = ? AND id2 = ?";

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, entity.getFriendsSince());
            bindId(statement, 2, entity.getId());

            if(statement.executeUpdate() == 0) {
                return Optional.of(entity);
            }
            return Optional.empty();
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not update friendship: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Friendship> delete(FriendshipId id) {
        if (id == null) {
            throw new IllegalArgumentException("Friendship ID cannot be null");
        }

        String sql = """
                DELETE FROM friendships
                WHERE id1 = ? AND id2 = ?
                RETURNING id1, id2, friends_from
                """;

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            bindId(statement, 1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if(resultSet.next()) {
                    Friendship friendship = readFriendship(resultSet);
                    return Optional.of(friendship);
                }
                return Optional.empty();
            }
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not delete friendship: " + e.getMessage(), e);
        }
    }

    private void bindId(PreparedStatement statement, int firstIndex, FriendshipId id) throws SQLException {
        statement.setLong(firstIndex, id.getFirstUserId());
        statement.setLong(firstIndex + 1, id.getSecondUserId());
    }

    private Friendship readFriendship(ResultSet rows) throws SQLException {
        return new Friendship(
                rows.getLong("id1"),
                rows.getLong("id2"),
                rows.getObject("friends_from", LocalDateTime.class));
    }

    @Override
    public Page<Friendship> findAllOnPage(Pageable pageable) {
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            int totalNumberOfFriendships = count(connection);

            List<Friendship> friendshipsOnPage = new ArrayList<>();
            if (totalNumberOfFriendships > 0) {
                friendshipsOnPage = findAllOnPage(connection, pageable);
            }

            return new Page<>(friendshipsOnPage, totalNumberOfFriendships);
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not read friendship page: " + e.getMessage(), e);
        }
    }

    /**
     * Reads a page of friendships using the supplied connection.
     * @param connection open database connection
     * @param pageable page request
     * @return friendships on the requested page, ordered by both participant IDs
     * @throws SQLException if the query fails
     */
    private List<Friendship> findAllOnPage(Connection connection, Pageable pageable)
            throws SQLException {
        String sql = """
            SELECT id1, id2, friends_from
            FROM friendships
            ORDER BY id1, id2
            LIMIT ? OFFSET ?
            """;
        List<Friendship> friendships = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, pageable.pageSize());
            statement.setLong(2, pageable.offset());

            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    friendships.add(readFriendship(rows));
                }
            }
        }

        return friendships;
    }

    /**
     * Counts all friendships using the supplied connection.
     * @param connection open database connection
     * @return total number of friendships
     * @throws SQLException if the query fails
     */
    private int count(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) FROM friendships";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getInt(1);
        }
    }

    /**
     * Returns the requested page of friends and the total number of friends.
     * @param userId ID of the user whose friends are requested
     * @param pageable page request
     * @return the friends on the requested page and their total count across all pages
     * @throws IllegalArgumentException if userId is null
     * @throws RepositoryException if the database queries fail
     */
    public Page<User> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            int totalNumberOfFriends = countFriends(connection, userId);

            List<User> friendsOnPage = List.of();
            if (pageable.offset() < totalNumberOfFriends) {
                friendsOnPage = readFriendsOnPage(connection, userId, pageable);
            }

            return new Page<>(friendsOnPage, totalNumberOfFriends);
        } catch (SQLException e) {
            throw new RepositoryException("Could not read friends page: " + e.getMessage(), e);
        }
    }

    /**
     * Reads the requested page of friends, ordered by user ID.
     * @param connection open database connection
     * @param userId ID of the user whose friends are requested
     * @param pageable page request
     * @return the users on the requested page
     * @throws SQLException if the query fails
     */
    private List<User> readFriendsOnPage(Connection connection, Long userId, Pageable pageable)
            throws SQLException {
        String sql = """
            SELECT u.id, u.first_name, u.last_name, u.username
            FROM friendships f
            JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END
            WHERE f.id1 = ? OR f.id2 = ?
            ORDER BY u.id
            LIMIT ? OFFSET ?
            """;

        List<User> friends = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            statement.setLong(3, userId);
            statement.setInt(4, pageable.pageSize());
            statement.setLong(5, pageable.offset());

            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    friends.add(new User(
                            rows.getLong("id"),
                            rows.getString("first_name"),
                            rows.getString("last_name"),
                            rows.getString("username"),
                            null));
                }
            }
        }

        return friends;
    }

    /**
     * Counts all friends of the given user.
     * @param connection open database connection
     * @param userId ID of the user whose friends are counted
     * @return the total number of friends
     * @throws SQLException if the query fails
     */
    private int countFriends(Connection connection, Long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM friendships WHERE id1 = ? OR id2 = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);

            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }
}
