package com.cbt.adminservice;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("api/v1")
public class MainController {
    BusrouteRepository busrouteRepository;
    AuthService authService;

    MainController(BusrouteRepository busrouteRepository, AuthService authService) {
        this.busrouteRepository = busrouteRepository;
        this.authService = authService;
    }

    @PostMapping("addRoute")
    public ResponseEntity<String> addRoute(@RequestBody Busroute busroute, @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        String username = authService.getUsername(token);
        busrouteRepository.save(busroute);
        return ResponseEntity.ok("New Busroute added by admin: " + username);
    }

    @PutMapping("editRoute")
    public ResponseEntity<String> editRoute(@RequestBody Busroute busroute, @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        busrouteRepository.save(busroute);
        return ResponseEntity.ok("Edited Busroute");
    }

    @DeleteMapping("deleteRoute/{busNumber}")
    public ResponseEntity<String> deleteRoute(@PathVariable String busNumber, @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        busrouteRepository.deleteById(busNumber);
        return ResponseEntity.ok("Deleted Busroute");
    }

    private String extractToken(String authHeader) {
        if(authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    @GetMapping("fetchRoute/{busNumber}")
    public ResponseEntity<?> fetchRoute(@PathVariable String busNumber) {
        Optional<Busroute> route = busrouteRepository.findById(busNumber);
        if(route.isEmpty()) {
            return ResponseEntity.status(404).body("Route not found for bus number: " + busNumber);
        }
        return ResponseEntity.ok(route.get());
    }

    @GetMapping("fetchAllRoutes")
    public ResponseEntity<Iterable<Busroute>> fetchAllRoutes() {
        return ResponseEntity.ok(busrouteRepository.findAll());
    }
}