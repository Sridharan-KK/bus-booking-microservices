package com.cbt.authservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("api/v1")
public class AuthController {

    @Autowired
    private CredentialRepository credentialRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("register")
    public ResponseEntity<String> register(@RequestBody Credential credential) {
        // Check if user already exists
        Optional<Credential> existing = credentialRepository.findById(credential.getUsername());
        if (existing.isPresent()) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        // Encode password
        credential.setPassword(passwordEncoder.encode(credential.getPassword()));
        
        // Set default role if not provided
        if(credential.getRole() == null || credential.getRole().isEmpty()) {
            credential.setRole("ROLE_USER");
        }
        
        // Save user
        credentialRepository.save(credential);
        
        return ResponseEntity.ok("User registered successfully with role: " + credential.getRole());
    }

    @PostMapping("login")
    public ResponseEntity<?> login(@RequestBody Credential credential) {
        Optional<Credential> userOpt = credentialRepository.findById(credential.getUsername());
        
        if (userOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Invalid username or password");
        }

        Credential user = userOpt.get();
        
        // Verify password
        if (passwordEncoder.matches(credential.getPassword(), user.getPassword())) {
            // Generate simple token (username:role as base64)
            String token = java.util.Base64.getEncoder().encodeToString(
                (user.getUsername() + ":" + user.getRole()).getBytes()
            );
            return ResponseEntity.ok(new LoginResponse(token, user.getUsername(), user.getRole()));
        } else {
            return ResponseEntity.badRequest().body("Invalid username or password");
        }
    }

    static class LoginResponse {
        private String token;
        private String username;
        private String role;

        public LoginResponse(String token, String username, String role) {
            this.token = token;
            this.username = username;
            this.role = role;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    @PostMapping("validate")
    public ResponseEntity<Boolean> validateUser(@RequestBody TokenRequest tokenRequest) {
        try {
            String decoded = new String(java.util.Base64.getDecoder().decode(tokenRequest.getToken()));
            String username = decoded.split(":")[0];
            return ResponseEntity.ok(credentialRepository.existsById(username));
        } catch (Exception e) {
            return ResponseEntity.ok(false);
        }
    }

    @PostMapping("validateAdmin")
    public ResponseEntity<Boolean> validateAdmin(@RequestBody TokenRequest tokenRequest) {
        try {
            String decoded = new String(java.util.Base64.getDecoder().decode(tokenRequest.getToken()));
            String[] parts = decoded.split(":");
            String username = parts[0];
            String role = parts.length > 1 ? parts[1] : "";
            
            Optional<Credential> userOpt = credentialRepository.findById(username);
            if(userOpt.isEmpty()) {
                return ResponseEntity.ok(false);
            }
            return ResponseEntity.ok("ROLE_ADMIN".equals(role) && "ROLE_ADMIN".equals(userOpt.get().getRole()));
        } catch (Exception e) {
            return ResponseEntity.ok(false);
        }
    }

    @PostMapping("getRole")
    public ResponseEntity<String> getRole(@RequestBody TokenRequest tokenRequest) {
        try {
            String decoded = new String(java.util.Base64.getDecoder().decode(tokenRequest.getToken()));
            String[] parts = decoded.split(":");
            return ResponseEntity.ok(parts.length > 1 ? parts[1] : "ROLE_USER");
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("getUsername")
    public ResponseEntity<String> getUsername(@RequestBody TokenRequest tokenRequest) {
        try {
            String decoded = new String(java.util.Base64.getDecoder().decode(tokenRequest.getToken()));
            String username = decoded.split(":")[0];
            return ResponseEntity.ok(username);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    static class TokenRequest {
        private String token;
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
    }
}
