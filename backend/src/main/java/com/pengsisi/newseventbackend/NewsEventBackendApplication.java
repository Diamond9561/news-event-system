package com.pengsisi.newseventbackend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.pengsisi.newseventbackend.mapper")
public class NewsEventBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(NewsEventBackendApplication.class, args);
    }
}