package repository.db;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import repository.Repository;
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
public final class FriendRequestDbRepository implements Repository<Long, FriendRequest> {

    private static final String COLUMNS = "id, from_id, to_id, status, date";

    private final String url;
    private final String user;
    private final String password;

    /** Creates a repository using the given PostgreSQL credentials. */
    public FriendRequestDbRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Optional<FriendRequest> findOne(Long id) {
        requireId(id);
        return query("SELECT " + COLUMNS + " FROM friend_requests WHERE id = ?",
                id).stream().findFirst();
    }

    @Override
    public Iterable<FriendRequest> findAll() {
        return query("SELECT " + COLUMNS + " FROM friend_requests ORDER BY id");
    }

    /** Returns the recipient's requests, newest first. */
    public List<FriendRequest> findReceived(long userId) {
        return query("SELECT " + COLUMNS
                + " FROM friend_requests WHERE to_id = ? ORDER BY id DESC", userId);
    }

    /** Returns whether either participant already has a pending request to the other. */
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
        } catch (SQLException e) {
            throw new RepositoryException("Could not check pending requests: " + e.getMessage(), e);
        }
    }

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
        } catch (SQLException e) {
            throw new RepositoryException("Could not update friend request: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<FriendRequest> delete(Long id) {
        requireId(id);
        return query("DELETE FROM friend_requests WHERE id = ? RETURNING " + COLUMNS,
                id).stream().findFirst();
    }

    /**
     * Records a pending request's response and creates the friendship on approval.
     * @return whether the recipient still had a pending request to answer
     */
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

    /** Executes a query that returns request rows. */
    private List<FriendRequest> query(String sql, long... ids) {
        List<FriendRequest> requests = new ArrayList<>();

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) {
                statement.setLong(i + 1, ids[i]);
            }

            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    requests.add(new FriendRequest(
                            rows.getLong("id"),
                            rows.getLong("from_id"),
                            rows.getLong("to_id"),
                            FriendRequestStatus.valueOf(rows.getString("status")),
                            rows.getObject("date", LocalDateTime.class)));
                }
            }
            return requests;
        } catch (SQLException e) {
            throw new RepositoryException("Could not access friend requests: " + e.getMessage(), e);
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
