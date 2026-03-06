package com.cbt.bookingservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Objects;

@Service
public class BookingService {

    @Autowired
    private WebClient webClient;


    public String checkSeatAvailability(String busnumber) {
        Businventory businventoryResponseEntity = webClient.get().uri("http://gateway-server:8072/inventory-service/api/v1/fetchInventory/"+busnumber).retrieve()
                .bodyToMono(Businventory.class).block();
        if(businventoryResponseEntity!=null){
            return Objects.requireNonNull(businventoryResponseEntity).getAvailableseats();

        }
        return null;
    }

    public String fetchRouteDetails(String busnumber) {
        try {
            String routeDetails = webClient.get()
                .uri("http://gateway-server:8072/admin-service/api/v1/fetchRoute/" + busnumber)
                .retrieve()
                .bodyToMono(String.class)
                .block();
            return routeDetails;
        } catch (Exception e) {
            return null;
        }
    }
}
