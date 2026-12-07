package com.excelpdf;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ExcelPdfApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExcelPdfApplication.class, args);
    }
}
