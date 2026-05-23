package com.logistics;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.logistics.mapper")
@EnableScheduling
public class LogisticsApplication {
    public static void main(String[] args) {
        SpringApplication.run(LogisticsApplication.class, args);
        System.out.println("===========================================");
        System.out.println("  智能物流配送系统启动成功！");
        System.out.println("  接口文档: http://localhost:8080/doc.html");
        System.out.println("===========================================");
    }
}
