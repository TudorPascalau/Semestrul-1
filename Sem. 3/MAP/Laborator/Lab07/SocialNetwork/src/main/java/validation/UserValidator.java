package validation;
import domain.User;

/**
 * Requires a positive user ID and nonempty first and last names containing only letters.
 */
public class UserValidator implements Validator<User> {
    /**
     * Creates the user validation strategy.
     */
    public UserValidator() {}

    @Override
    public void validate(User user) {
        if (user == null) throw new ValidationException("User cannot be null");
        StringBuilder errors = new StringBuilder();
        if (user.getId() <= 0) errors.append("User ID must be positive. ");
        checkName(user.getFirstName(), "First name", errors);
        checkName(user.getLastName(), "Last name", errors);

        if (user.getUsername() == null
                || !user.getUsername().matches("[a-z0-9_]{3,30}")) {
            errors.append("Username must contain 3 to 30 letters, digits or underscores. ");
        }

        if (!errors.isEmpty()) throw new ValidationException(errors.toString().trim());
    }

    private void checkName(String name, String label, StringBuilder errors) {
        if (name == null || name.isBlank()) errors.append(label).append(" cannot be empty. ");
        else if (!name.matches("\\p{L}+(-\\p{L}+)*")) {
            errors.append(label).append(" must contain only letters, optionally separated by hyphens. ");
        }
    }
}
