package com.cbt.bookingservice;

import com.google.gson.Gson;
import jakarta.jms.ObjectMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.Random;

@RestController
@RequestMapping("api/v1")
public class MainRestController {
    private static final Logger LOGGER = LoggerFactory.getLogger(MainRestController.class);

    BookingRepository bookingRepository;
    PassengerRepository passengerRepository;
    BookingService bookingService;
    AuthService authService;
    @Autowired
    private JmsTemplate jmsTemplate;
    @Autowired
    Environment environment;

    MainRestController(BookingRepository bookingRepository, PassengerRepository passengerRepository,
                       BookingService bookingService, AuthService authService)
    {
        this.bookingRepository = bookingRepository;
        this.passengerRepository = passengerRepository;
        this.bookingService = bookingService;
        this.authService = authService;
    }
    @PostMapping("createBooking")
    public ResponseEntity<String> addBooking(@RequestBody Booking booking, @RequestHeader(value = "Authorization", required = false) String authHeader){
        LOGGER.info("environment  {}", environment.getProperty("local.server.port"));
        
        // Extract token from Authorization header
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Authentication required. Please provide Authorization header with Bearer token.");
        }
        
        // Validate token
        if(!authService.validateUser(token)) {
            return ResponseEntity.status(401).body("Invalid token. Please login first.");
        }
        
        // Get username from token
        String username = authService.getUsername(token);
        if(username == null) {
            return ResponseEntity.status(401).body("Invalid token.");
        }
        
        // Set customer username in booking
        booking.setCustomerusername(username);
        
        // Generate booking number
        Random rand = new Random();
        booking.setBookingnumber(String.valueOf(rand.nextInt(100000)));
        booking.setStatus("Pending");
        
        // Set booking date
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy");
        booking.setBookingdate(today.format(formatter));
        
        try {
            // Fetch route details to populate source and destination
            String routeDetails = bookingService.fetchRouteDetails(booking.getBusnumber());
            if(routeDetails != null) {
                // Parse route details (assuming JSON format)
                com.google.gson.JsonObject routeJson = new com.google.gson.JsonParser().parse(routeDetails).getAsJsonObject();
                booking.setSource(routeJson.get("source").getAsString());
                booking.setDestination(routeJson.get("destination").getAsString());
            }
            
            String result = bookingService.checkSeatAvailability(booking.getBusnumber());
            if(result ==null){
                return  ResponseEntity.ok("Wrong bus number");
            }else {
                if (Integer.parseInt(result) >= Integer.parseInt(booking.getNumberofseats())) {

                    bookingRepository.save(booking);

                    jmsTemplate.convertAndSend("busservice", booking.toString());
                    return ResponseEntity.ok("Ticket Booked for user: " + username + ". Booking ID: " + booking.getBookingnumber());
                } else {
                    return ResponseEntity.ok("No seats available");
                }
            }
        } catch (Exception e) {
            LOGGER.error("Error creating booking: {}", e.getMessage());
            // Rollback: Delete the booking if it was created
            if(booking.getBookingnumber() != null) {
                bookingRepository.deleteById(booking.getBookingnumber());
            }
            return ResponseEntity.status(500).body("Booking failed. Please try again.");
        }

    }

    private String extractToken(String authHeader) {
        if(authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    @GetMapping("fetchBooking/{bookingNumber}")
    public ResponseEntity<?> fetchBooking(@PathVariable String bookingNumber, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Authentication required");
        }
        
        String username = authService.getUsername(token);
        if(username == null) {
            return ResponseEntity.status(401).body("Invalid token");
        }
        
        Optional<Booking> bookingOpt = bookingRepository.findById(bookingNumber);
        if(bookingOpt.isEmpty()) {
            return ResponseEntity.status(404).body("Booking not found");
        }
        
        Booking booking = bookingOpt.get();
        
        // Check if user is admin or booking owner
        boolean isAdmin = authService.validateAdmin(token);
        boolean isOwner = username.equals(booking.getCustomerusername());
        
        if(!isAdmin && !isOwner) {
            return ResponseEntity.status(403).body("Access denied. You can only view your own bookings.");
        }
        
        return ResponseEntity.ok(bookingOpt);
    }

    @GetMapping("fetchAllBookings")
    public ResponseEntity<?> fetchAllBookings(@RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        return ResponseEntity.ok(bookingRepository.findAll());
    }

    @GetMapping("fetchMyBookings")
    public ResponseEntity<?> fetchMyBookings(@RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Authentication required");
        }
        
        String username = authService.getUsername(token);
        if(username == null) {
            return ResponseEntity.status(401).body("Invalid token");
        }
        
        // Filter bookings by customer username
        Iterable<Booking> allBookings = bookingRepository.findAll();
        java.util.List<Booking> userBookings = new java.util.ArrayList<>();
        
        for(Booking booking : allBookings) {
            if(username.equals(booking.getCustomerusername())) {
                userBookings.add(booking);
            }
        }
        
        return ResponseEntity.ok(userBookings);
    }

    @JmsListener(destination = "inventory-service-queue")
    public void receiveMessage(@Payload String message){
        LOGGER.info("Received message: {}", message);
        Booking booking = new Gson().fromJson(message, Booking.class);
        LOGGER.info("Message Consumed   {}",booking.getBookingnumber());
        booking.setStatus("Confirmed");
        // Internal update - bypass security
        bookingRepository.save(booking);
        Random rand = new Random();
        for (int i = 0; i < Integer.parseInt(booking.getNumberofseats()); i++) {
            Passenger passenger = new Passenger();
            passenger.setPassengerid(String.valueOf(rand.nextInt(1000)));
            passenger.setBookingnumber(String.valueOf(booking.getBookingnumber()));
            passengerRepository.save(passenger);
        }
    }

    @PutMapping("editBooking")
    public ResponseEntity<String> editBooking(@RequestBody Booking booking, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        bookingRepository.save(booking);
        return ResponseEntity.ok("booking edited");
    }

    @DeleteMapping("deleteBooking/{bookingNumber}")
    public ResponseEntity<String> deleteBooking(@PathVariable String bookingNumber, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        bookingRepository.deleteById(bookingNumber);
        return ResponseEntity.ok("booking deleted");
    }

    @PostMapping("cancelBooking/{bookingNumber}")
    public ResponseEntity<String> cancelBooking(@PathVariable String bookingNumber, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Authentication required");
        }
        
        String username = authService.getUsername(token);
        if(username == null) {
            return ResponseEntity.status(401).body("Invalid token");
        }
        
        Optional<Booking> bookingOpt = bookingRepository.findById(bookingNumber);
        if(bookingOpt.isEmpty()){
            return ResponseEntity.ok("Booking not found");
        }
        
        Booking booking = bookingOpt.get();
        
        // Verify booking belongs to user
        if(!username.equals(booking.getCustomerusername())) {
            return ResponseEntity.status(403).body("You can only cancel your own bookings");
        }
        
        if(!"Confirmed".equals(booking.getStatus())){
            return ResponseEntity.ok("Only confirmed bookings can be cancelled");
        }
        
        // Update booking status to Cancelled
        booking.setStatus("Cancelled");
        bookingRepository.save(booking);
        
        // Send cancellation message to restore inventory
        jmsTemplate.convertAndSend("booking-cancellation-queue", booking.toString());
        
        return ResponseEntity.ok("Booking cancelled successfully");
    }

}
