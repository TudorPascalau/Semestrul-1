package repository.db;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import repository.FriendRequestRepository;
import repository.RepositoryException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stores friend requests in PostgreSQL. */
public final class FriendRequestDbRepository implements FriendRequestRepository {

    private static final String COLUMNS = "id, from_id, to_id, status, date";

    private final String url;
    private final String user;
    private final String password;

    /**
     * Creates a repository using the given PostgreSQL connection settings.
     * @param url JDBC URL of the database
     * @param user database username
     * @param password database password
     */
    public FriendRequestDbRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Finds a friend request by its ID.
     * @param id request ID
     * @return the matching request, or an empty optional if the ID is absent
     * @throws IllegalArgumentException if the ID is null
     * @throws RepositoryException if the database query fails
     */
    @Override
    public Optional<FriendRequest> findOne(Long id) {
        requireId(id);
        String sql = "SELECT " + COLUMNS + " FROM friend_requests WHERE id = ?";

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);

            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return Optional.of(readRequest(rows));
                }
                return Optional.empty();
            }
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not find friend request: " + e.getMessage(), e);
        }
    }

    /**
     * Lists all stored friend requests in ascending ID order.
     * @return all stored requests, or an empty iterable if there are none
     * @throws RepositoryException if the database query fails
     */
    @Override
    public Iterable<FriendRequest> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM friend_requests ORDER BY id";
        List<FriendRequest> requests = new ArrayList<>();

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                requests.add(readRequest(rows));
            }
            return requests;
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not list friend requests: " + e.getMessage(), e);
        }
    }

    /**
     * Lists requests received by a user, including answered requests, in descending ID order.
     * @param userId recipient's user ID
     * @return the received requests, or an empty list if there are none
     * @throws RepositoryException if the database query fails
     */
    @Override
    public List<FriendRequest> findReceived(long userId) {
        String sql = "SELECT " + COLUMNS + " FROM friend_requests WHERE to_id = ? ORDER BY id DESC";
        List<FriendRequest> requests = new ArrayList<>();

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);

            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    requests.add(readRequest(rows));
                }
            }
            return requests;
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not list received requests: " + e.getMessage(), e);
        }
    }

    private FriendRequest readRequest(ResultSet row) throws SQLException {
        return new FriendRequest(
                row.getLong("id"),
                row.getLong("from_id"),
                row.getLong("to_id"),
                FriendRequestStatus.valueOf(row.getString("status")),
                row.getObject("date", LocalDateTime.class)
        );
    }


    /**
     * Inserts a friend request and assigns the database-generated ID to the entity.
     * @param entity request to insert
     * @return an empty optional after a successful insert
     * @throws IllegalArgumentException if the request is null
     * @throws RepositoryException if an existing friendship or an insert conflict prevents
     *         the insert, or if the database operation fails
     */
    @Override
    public Optional<FriendRequest> save(FriendRequest entity) {
        requireEntity(entity);

        String sql = """
                INSERT INTO friend_requests (from_id, to_id, status, date)
                SELECT ?, ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM friendships WHERE id1 = ? AND id2 = ?
                )
                ON CONFLICT DO NOTHING
                RETURNING id
                """;

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFields(statement, entity);
            statement.setLong(5, Math.min(entity.getFrom(), entity.getTo()));
            statement.setLong(6, Math.max(entity.getFrom(), entity.getTo()));

            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new RepositoryException(
                            "A friendship or pending request already exists between these users.");
                }
                entity.setId(rows.getLong("id"));
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not save friend request: " + e.getMessage(), e);
        }
    }

    /**
     * Replaces the stored sender, recipient, status and date for the request's ID.
     * @param entity request containing the new field values
     * @return an empty optional if the request was updated, or the supplied request if its ID is absent
     * @throws IllegalArgumentException if the request is null
     * @throws RepositoryException if the database update fails
     */
    @Override
    public Optional<FriendRequest> update(FriendRequest entity) {
        requireEntity(entity);

        String sql = """
                UPDATE friend_requests
                SET from_id = ?, to_id = ?, status = ?, date = ?
                WHERE id = ?
                """;

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFields(statement, entity);
            statement.setLong(5, entity.getId());
            return statement.executeUpdate() == 1 ? Optional.empty() : Optional.of(entity);
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not update friend request: " + e.getMessage(), e);
        }
    }

    /**
     * Deletes a friend request by its ID and returns the deleted request.
     * @param id request ID
     * @return the deleted request, or an empty optional if the ID is absent
     * @throws IllegalArgumentException if the ID is null
     * @throws RepositoryException if the database delete fails
     */
    @Override
    public Optional<FriendRequest> delete(Long id) {
        requireId(id);
        String sql = "DELETE FROM friend_requests WHERE id = ? RETURNING " + COLUMNS;

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);

            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return Optional.of(readRequest(rows));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not delete friend request: " + e.getMessage(), e);
        }
    }

    /**
     * Checks for a pending request between two users in either direction.
     * @param firstId first user's ID
     * @param secondId second user's ID
     * @return {@code true} if a pending request exists between the specified users
     * @throws RepositoryException if the database query fails
     */
    @Override
    public boolean hasPendingBetween(long firstId, long secondId) {
        String sql = """
                SELECT 1 FROM friend_requests
                WHERE status = 'PENDING'
                  AND LEAST(from_id, to_id) = ?
                  AND GREATEST(from_id, to_id) = ?
                """;

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, Math.min(firstId, secondId));
            statement.setLong(2, Math.max(firstId, secondId));

            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
        catch (SQLException e) {
            throw new RepositoryException("Could not check pending requests: " + e.getMessage(), e);
        }
    }

    /**
     * Records a response to a pending request belonging to the specified recipient.
     * On approval, creates the friendship if absent in the same SQL statement.
     * On rejection, only the request status changes.
     * @param requestId ID of the request to answer
     * @param recipientId user ID of the recipient answering the request
     * @param status response, either APPROVED or REJECTED
     * @return true if the response was recorded, or false if no pending
     *         request matched the request ID and recipient
     * @throws IllegalArgumentException if the status is neither approved nor rejected
     * @throws RepositoryException if the database operation fails
     */
    @Override
    public boolean respond(long requestId, long recipientId, FriendRequestStatus status) {
        if (status != FriendRequestStatus.APPROVED && status != FriendRequestStatus.REJECTED) {
            throw new IllegalArgumentException("The response must be APPROVED or REJECTED.");
        }

        String sql = """
                WITH answered AS (
                    UPDATE friend_requests SET status = ?
                    WHERE id = ? AND to_id = ? AND status = 'PENDING'
                    RETURNING from_id, to_id, status
                ),
                saved_friendship AS (
                    INSERT INTO friendships (id1, id2, friends_from)
                    SELECT LEAST(from_id, to_id), GREATEST(from_id, to_id),
                           LOCALTIMESTAMP
                    FROM answered
                    WHERE status = 'APPROVED'
                    ON CONFLICT (id1, id2) DO NOTHING
                )
                SELECT 1 FROM answered
                """;

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, requestId);
            statement.setLong(3, recipientId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not answer friend request: " + e.getMessage(), e);
        }
    }

    /** Binds the four persisted fields of a request in column order. */
    private void bindFields(PreparedStatement statement, FriendRequest request)
            throws SQLException {
        statement.setLong(1, request.getFrom());
        statement.setLong(2, request.getTo());
        statement.setString(3, request.getStatus().name());
        statement.setObject(4, request.getDate());
    }

    /** Opens a connection using the configured credentials. */
    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Rejects a missing request ID. */
    private static void requireId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Request ID cannot be null.");
        }
    }

    /** Rejects a missing request. */
    private static void requireEntity(FriendRequest entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Friend request cannot be null.");
        }
    }

}
