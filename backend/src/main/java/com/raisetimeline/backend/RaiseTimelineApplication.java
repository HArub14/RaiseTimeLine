package com.raisetimeline.backend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.raisetimeline.backend")
public class RaiseTimelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(RaiseTimelineApplication.class, args);
    }
}
