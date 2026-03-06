package com.cbt.paymentservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.Random;


@RestController
@RequestMapping("api/v1")
@Component
public class MainController {
    PaymentRepository paymentRepository;
    BookingRepository bookingRepository;
    DateTimeFormatter myFormatObj = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
    private static final Logger LOGGER = LoggerFactory.getLogger(MainController.class);
    @Autowired
    private JmsTemplate jmsTemplate;
    MainController(PaymentRepository paymentRepository, BookingRepository bookingRepository) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
    }

    @JmsListener(destination = "busservice")
    public void receiveMessage(String message) throws JsonProcessingException {
        LOGGER.info("Received message: {}", message);
        Booking booking = new Gson().fromJson(message, Booking.class);
        LOGGER.info("Message Consumed   {}",booking.getBusnumber());
        
        // Simulate payment processing delay
        try {
            Thread.sleep(3000); // 3 second delay
            LOGGER.info("Payment processing completed for booking: {}", booking.getBookingnumber());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        Payment payment = new Payment();
        payment.setBookingnumber(booking.getBookingnumber());
        payment.setBookingid(booking.getBookingnumber());
        payment.setPaymentstatus("Completed");
        
        // Fetch route price and calculate total amount
        try {
            org.springframework.web.reactive.function.client.WebClient webClient = 
                org.springframework.web.reactive.function.client.WebClient.builder().build();
            String routeDetails = webClient.get()
                .uri("http://gateway-server:8072/admin-service/api/v1/fetchRoute/" + booking.getBusnumber())
                .retrieve()
                .bodyToMono(String.class)
                .block();
            
            if(routeDetails != null) {
                com.google.gson.JsonObject routeJson = new com.google.gson.JsonParser().parse(routeDetails).getAsJsonObject();
                double price = routeJson.get("price").getAsDouble();
                int seats = Integer.parseInt(booking.getNumberofseats());
                double totalAmount = price * seats;
                payment.setAmount(String.valueOf(totalAmount));
            } else {
                payment.setAmount("0");
            }
        } catch (Exception e) {
            LOGGER.error("Error fetching route price: {}", e.getMessage());
            payment.setAmount("0");
        }
        
        addPayment(payment);
        jmsTemplate.convertAndSend("payment-service-queue", message);
    }

    @PostMapping("addPayment")
    public ResponseEntity<String> addPayment(@RequestBody Payment payment) {
        Random rand = new Random();
        payment.setPaymentnumber(String.valueOf(rand.nextInt(1000)));
        payment.setBookingnumber(payment.getBookingnumber());
        LocalDateTime myObj = LocalDateTime.now();
        payment.setDateofpayment(myObj.format(myFormatObj));
        paymentRepository.save(payment);
        return ResponseEntity.ok("Payment Added");
    }

    @PutMapping("editPayment")
    public ResponseEntity<String> editPayment(@RequestBody Payment payment) {
        paymentRepository.save(payment);
        return ResponseEntity.ok("Edited Payment");
    }

    @DeleteMapping("deletePayment/{paymentNumber}")
    public ResponseEntity<String> deletePayment(@PathVariable String paymentNumber) {
        paymentRepository.deleteById(paymentNumber);
        return ResponseEntity.ok("Deleted Payment");
    }

    @GetMapping("fetchPayment/{paymentNumber}")
    public ResponseEntity<Optional<Payment>> fetchPayment(@PathVariable String paymentNumber) {
        return ResponseEntity.ok(paymentRepository.findById(paymentNumber));
    }
}