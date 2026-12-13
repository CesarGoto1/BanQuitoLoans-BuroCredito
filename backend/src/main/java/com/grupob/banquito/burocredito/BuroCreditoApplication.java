package com.grupob.banquito.burocredito;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@Modulithic(systemName = "Buró de Crédito")
@SpringBootApplication
public class BuroCreditoApplication {

    public static void main(String[] args) {
        SpringApplication.run(BuroCreditoApplication.class, args);
    }
}
