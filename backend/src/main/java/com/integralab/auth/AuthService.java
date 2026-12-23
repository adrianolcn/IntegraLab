package com.integralab.auth;

import com.integralab.security.JwtService;
import com.integralab.users.User;
import com.integralab.users.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = UserRepository.normalizeEmail(request.getEmail());
        if (userRepository.existsByNormalizedEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = new User(
                request.getName(),
                email,
                passwordEncoder.encode(request.getPassword())
        );

        userRepository.save(user);
        
        org.springframework.security.core.userdetails.UserDetails userDetails = 
                new org.springframework.security.core.userdetails.User(user.getEmail(), user.getPasswordHash(), java.util.Collections.emptyList());
        
        String jwtToken = jwtService.generateToken(java.util.Map.of("version", user.getAuthVersion()), userDetails);
        
        return new AuthResponse(jwtToken, mapToDto(user));
    }

    public AuthResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        org.springframework.security.core.userdetails.UserDetails userDetails = 
                new org.springframework.security.core.userdetails.User(user.getEmail(), user.getPasswordHash(), java.util.Collections.emptyList());
        
        String jwtToken = jwtService.generateToken(java.util.Map.of("version", user.getAuthVersion()), userDetails);
        
        return new AuthResponse(jwtToken, mapToDto(user));
    }
    
    public UserDto getMe(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return mapToDto(user);
    }

    private UserDto mapToDto(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getTotalXp(),
                user.getLevel(), user.isEmailVerified()
        );
    }
}
