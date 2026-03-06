package com.cbt.bookingservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class AuthService {

    @Autowired
    private WebClient webClient;

    public boolean validateUser(String token) {
        try {
            Boolean isValid = webClient.post()
                .uri("http://gateway-server:8072/auth-service/api/v1/validate")
                .bodyValue("{\"token\":\"" + token + "\"}")
                .header("Content-Type", "application/json")
                .retrieve()
                .bodyToMono(Boolean.class)
                .block();
            
            return isValid != null && isValid;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean validateAdmin(String token) {
        try {
            Boolean isAdmin = webClient.post()
                .uri("http://gateway-server:8072/auth-service/api/v1/validateAdmin")
                .bodyValue("{\"token\":\"" + token + "\"}")
                .header("Content-Type", "application/json")
                .retrieve()
                .bodyToMono(Boolean.class)
                .block();
            
            return isAdmin != null && isAdmin;
        } catch (Exception e) {
            return false;
        }
    }

    public String getUsername(String token) {
        try {
            String username = webClient.post()
                .uri("http://gateway-server:8072/auth-service/api/v1/getUsername")
                .bodyValue("{\"token\":\"" + token + "\"}")
                .header("Content-Type", "application/json")
                .retrieve()
                .bodyToMono(String.class)
                .block();
            
            return username;
        } catch (Exception e) {
            return null;
        }
    }
}
