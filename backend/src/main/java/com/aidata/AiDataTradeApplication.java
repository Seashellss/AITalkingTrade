package com.aidata;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.aidata.mapper")
public class AiDataTradeApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiDataTradeApplication.class, args);
    }
}