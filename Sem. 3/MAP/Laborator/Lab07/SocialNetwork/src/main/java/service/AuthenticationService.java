package service;

import domain.User;
import repository.PasswordHasher;
import repository.Repository;
import validation.ValidationException;

import java.util.Locale;
import java.util.Optional;

import static util.StreamHelper.stream;

public final class AuthenticationService {
    private final Repository<Long, User> userRepository;

    public AuthenticationService(Repository<Long, User> userRepository) {
        this.userRepository = userRepository;
    }

    public User authenticate(String username, String password) {
        return findUserByUsername(normalizeUsername(username))
                .filter(user -> PasswordHasher.matches(password, user.getPasswordHash()))
                .orElseThrow(() -> new ServiceException("Invalid username or password."));
    }

    public Optional<User> findUser(Long id) {
        return userRepository.findOne(id);
    }

    String normalizeUsername(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }

    void ensureUsernameAvailable(String normalizedUsername, Long currentUserId) {
        if (findUserByUsername(normalizedUsername)
                .filter(user -> !user.getId().equals(currentUserId))
                .isPresent()) {
            throw new ValidationException("This username is already in use.");
        }
    }

    String hashNewPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Enter a password.");
        }

        return PasswordHasher.hash(password);
    }

    String updatedPasswordHash(User current, String newPassword) {
        if (newPassword == null || newPassword.isEmpty()) {
            return current.getPasswordHash();
        }

        return hashNewPassword(newPassword);
    }

    private Optional<User> findUserByUsername(String normalizedUsername) {
        return stream(userRepository.findAll())
                .filter(user -> normalizedUsername.equals(user.getUsername()))
                .findFirst();
    }
}
