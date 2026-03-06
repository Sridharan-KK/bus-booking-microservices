package com.cbt.gatewaysever;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayseverApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayseverApplication.class, args);
    }

}
