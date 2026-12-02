package repository.file;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import repository.LocalFriendRequestRepository;

import java.time.LocalDateTime;

/** Stores records in the format id;fromId;toId;status;ISO-date. */
public final class FriendRequestFileRepository extends AbstractFileRepository<Long, FriendRequest> {
    public FriendRequestFileRepository(String fileName) {
        super(fileName, LocalFriendRequestRepository::validateStoredRequest);
        loadData();
    }

    @Override
    protected FriendRequest extractEntity(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 5) {
            throw new IllegalArgumentException("Expected id;fromId;toId;status;ISO-date");
        }
        return new FriendRequest(Long.parseLong(fields[0].trim()),
                Long.parseLong(fields[1].trim()), Long.parseLong(fields[2].trim()),
                FriendRequestStatus.valueOf(fields[3].trim()), LocalDateTime.parse(fields[4].trim()));
    }

    @Override
    protected String createEntityAsString(FriendRequest request) {
        return request.getId() + ";" + request.getFrom() + ";" + request.getTo() + ";"
                + request.getStatus() + ";" + request.getDate();
    }
}
