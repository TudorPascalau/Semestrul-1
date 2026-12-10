package domain;

/**
 * A user identified by a numeric ID.
 */
public class User extends Entity<Long> {
    private final String firstName;
    private final String lastName;

    private final String username;
    private final String passwordHash;

    /**
     * Creates a user account.
     * @param id user ID
     * @param firstName given name
     * @param lastName family name
     * @param username account name used at sign-in
     * @param passwordHash stored password hash, or {@code null} if the account has no password set
     * @throws IllegalArgumentException if the ID is null
     */
    public User(Long id, String firstName, String lastName,
                String username, String passwordHash) {
        super(id);
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    /**
     * Returns the given name.
     * @return the given name
     */
    public String getFirstName() { return firstName; }

    /**
     * Returns the family name.
     * @return the family name
     */
    public String getLastName() { return lastName; }

    /**
     * Returns the username.
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the password hash.
     * @return the password hash.
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Returns a readable description.
     * @return a readable description
     */
    @Override public String toString() {
        return "User: " + getId() + ", " + firstName + " " + lastName;
    }
}
