package com.cbt.inventoryservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@RestController
@RequestMapping("api/v1")
public class MainController {
    DateTimeFormatter myFormatObj = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    BusinventoryRepository businventoryRepository;
    AuthService authService;
    private static final Logger LOGGER = LoggerFactory.getLogger(MainController.class);
    @Autowired
    private JmsTemplate jmsTemplate;
    
    MainController(BusinventoryRepository businventoryRepository, AuthService authService)
    {
        this.businventoryRepository = businventoryRepository;
        this.authService = authService;
    }

    @PostMapping("addInventory")
    public ResponseEntity<String> addInventory(@RequestBody Businventory businventory, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        LocalDate myObj = LocalDate.now();
        businventory.setLastupdateddate(myObj.format(myFormatObj));
        businventoryRepository.save(businventory);
        return ResponseEntity.ok("New Businventory added");
    }

    @JmsListener(destination = "payment-service-queue")
    public void receiveMessage(String message) {
        LOGGER.info("Received message: {}", message);
        Booking booking = new Gson().fromJson(message, Booking.class);
        LOGGER.info("Message Consumed   {}",booking.getBusnumber());
        
        // Simulate inventory update delay
        try {
            Thread.sleep(2000); // 2 second delay
            LOGGER.info("Inventory update processing for booking: {}", booking.getBookingnumber());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        Optional<Businventory> inventoryOpt = businventoryRepository.findById(booking.getBusnumber());
        if(inventoryOpt.isPresent()) {
            Businventory businventory = new Businventory();
            businventory.setAvailableseats(String.valueOf(Integer.parseInt(inventoryOpt.get().getAvailableseats())-Integer.parseInt(booking.getNumberofseats())));
            businventory.setBusnumber(booking.getBusnumber());
            editInventoryInternal(businventory);
            jmsTemplate.convertAndSend("inventory-service-queue", message);
        } else {
            LOGGER.error("Inventory not found for bus: {}", booking.getBusnumber());
        }
    }

    @JmsListener(destination = "booking-cancellation-queue")
    public void handleCancellation(String message) {
        LOGGER.info("Received cancellation message: {}", message);
        Booking booking = new Gson().fromJson(message, Booking.class);
        LOGGER.info("Processing cancellation for bus: {}", booking.getBusnumber());
        
        // Restore seats to inventory
        Optional<Businventory> inventoryOpt = businventoryRepository.findById(booking.getBusnumber());
        if(inventoryOpt.isPresent()) {
            Businventory businventory = new Businventory();
            businventory.setBusnumber(booking.getBusnumber());
            businventory.setAvailableseats(String.valueOf(
                Integer.parseInt(inventoryOpt.get().getAvailableseats()) + 
                Integer.parseInt(booking.getNumberofseats())
            ));
            editInventoryInternal(businventory);
            LOGGER.info("Seats restored for bus: {}", booking.getBusnumber());
        } else {
            LOGGER.error("Inventory not found for bus: {}", booking.getBusnumber());
        }
    }

    // Internal method for JMS listeners - bypasses authentication
    private void editInventoryInternal(Businventory businventory){
        LocalDate myObj = LocalDate.now();
        businventory.setLastupdateddate(myObj.format(myFormatObj));
        businventoryRepository.save(businventory);
    }

    @PutMapping("editInventory")
    public ResponseEntity<String> editInventory(@RequestBody Businventory businventory, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        LocalDate myObj = LocalDate.now();
        businventory.setLastupdateddate(myObj.format(myFormatObj));
        businventoryRepository.save(businventory);
        return ResponseEntity.ok("Edited Businventory");
    }

    @DeleteMapping("deleteInventory/{busNumber}")
    public ResponseEntity<String> deleteInventory(@PathVariable String busNumber, @RequestHeader(value = "Authorization", required = false) String authHeader){
        String token = extractToken(authHeader);
        if(token == null) {
            return ResponseEntity.status(401).body("Admin authentication required");
        }
        
        if(!authService.validateAdmin(token)) {
            return ResponseEntity.status(403).body("Access denied. Admin role required.");
        }
        
        businventoryRepository.deleteById(busNumber);
        return ResponseEntity.ok("Deleted Businventory");
    }

    private String extractToken(String authHeader) {
        if(authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    @GetMapping("fetchInventory/{busNumber}")
    public ResponseEntity<?> fetchInventory(@PathVariable String busNumber){
        Optional<Businventory> inventory = businventoryRepository.findById(busNumber);
        if(inventory.isEmpty()) {
            return ResponseEntity.status(404).body("Inventory not found for bus number: " + busNumber);
        }
        return ResponseEntity.ok(inventory.get());
    }

    @GetMapping("fetchAllInventory")
    public ResponseEntity<?> fetchAllInventory(){
        return ResponseEntity.ok(businventoryRepository.findAll());
    }

}
