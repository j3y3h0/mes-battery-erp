package com.batteryerp.erp;

import org.springframework.boot.SpringApplication;

/**
 * Docker가 있을 때 Testcontainers PostgreSQL로 애플리케이션을 띄운다.
 * ./gradlew bootTestRun
 */
public class TestErpApplication {

    public static void main(String[] args) {
        SpringApplication.from(ErpApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
