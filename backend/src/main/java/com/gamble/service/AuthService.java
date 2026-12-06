package com.gamble.service;

import com.gamble.dto.LoginRequest;
import com.gamble.dto.RegisterRequest;
import com.gamble.model.User;
import com.gamble.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class AuthService {

    public static final String SESSION_USER_ID = "loggedInUserId";
    private static final Pattern BCRYPT_HASH = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        String username = request.getUsername().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)
                || userRepository.existsByEmailIgnoreCase(username)) {
            throw new IllegalArgumentException("Username is already taken");
        }

        if (userRepository.existsByEmailIgnoreCase(email)
                || userRepository.existsByUsernameIgnoreCase(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setBalance(50000L);

        return userRepository.save(user);
    }

    @Transactional
    public User login(LoginRequest request) {
        String identifier = request.getUsername().trim();
        User user = userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(identifier, identifier)
                .orElseThrow(() -> new IllegalArgumentException("Invalid username or password"));

        String storedPassword = user.getPassword();
        boolean isBcryptHash = storedPassword != null && BCRYPT_HASH.matcher(storedPassword).matches();
        boolean passwordMatches = isBcryptHash
                ? passwordEncoder.matches(request.getPassword(), storedPassword)
                : storedPassword != null && MessageDigest.isEqual(
                        request.getPassword().getBytes(StandardCharsets.UTF_8),
                        storedPassword.getBytes(StandardCharsets.UTF_8));

        if (!passwordMatches) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        // Upgrade accounts created by older versions that stored passwords in plain text.
        if (!isBcryptHash) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userRepository.save(user);
        }

        return user;
    }

    public Optional<User> findLoggedInUser(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }

        return userRepository.findById(userId);
    }
}
