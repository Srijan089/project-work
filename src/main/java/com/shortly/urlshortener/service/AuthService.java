package com.shortly.urlshortener.service;

import com.shortly.urlshortener.dto.AuthResponse;
import com.shortly.urlshortener.dto.LoginRequest;
import com.shortly.urlshortener.dto.RegisterRequest;
import com.shortly.urlshortener.exception.DuplicateEmailException;
import com.shortly.urlshortener.model.User;
import com.shortly.urlshortener.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Service for handling user registration and login workflows.
 * Connects the UserRepository, PasswordEncoder (BCrypt), and JwtService.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Registers a new user account.
     * <p>
     * 1. Checks if email is already in use
     * 2. Hashes the plaintext password with BCrypt
     * 3. Saves the new user to the database
     * 4. Generates and returns a JWT token so the user is immediately logged in
     *
     * @param request the registration details
     * @return AuthResponse containing the JWT token
     * @throws DuplicateEmailException if email is taken
     */
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(request.getEmail());
        }

        // BCrypt hashing happens here BEFORE hitting the repository
        String hashedPassword = passwordEncoder.encode(request.getPassword());

        User user = new User(request.getEmail(), hashedPassword, "ROLE_USER");
        User savedUser = userRepository.save(user);

        // Generate token for the newly created user
        String token = jwtService.generateToken(savedUser.getId(), savedUser.getEmail(), savedUser.getRole());

        return new AuthResponse(token, savedUser.getEmail(), savedUser.getRole());
    }

    /**
     * Authenticates an existing user and issues a JWT token.
     * <p>
     * 1. Looks up the user by email
     * 2. Verifies the provided plaintext password against the stored BCrypt hash
     * 3. If valid, generates a new JWT token
     *
     * @param request the login credentials
     * @return AuthResponse containing the JWT token
     * @throws BadCredentialsException if email not found or password incorrect
     */
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        // PasswordEncoder.matches() safely compares the plaintext password to the stored hash.
        // It automatically extracts the salt from the hash to perform the comparison.
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());

        return new AuthResponse(token, user.getEmail(), user.getRole());
    }
}
