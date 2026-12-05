package com.mymart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class MyMartApplication {

    public static void main(String[] args) {
        SpringApplication.run(MyMartApplication.class, args);
    }
}
