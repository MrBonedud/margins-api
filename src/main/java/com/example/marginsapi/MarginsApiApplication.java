package com.example.marginsapi;

import com.example.marginsapi.config.JwtProperties;
import com.example.marginsapi.config.BookApiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching
@EnableConfigurationProperties({JwtProperties.class, BookApiProperties.class})

@SpringBootApplication
public class MarginsApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MarginsApiApplication.class, args);
    }

}
