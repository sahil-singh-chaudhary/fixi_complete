package com.fixi;

import com.fixi.config.FixiPathsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(FixiPathsProperties.class)
public class FixiApplication {
    public static void main(String[] args) {
        SpringApplication.run(FixiApplication.class, args);
    }
}
