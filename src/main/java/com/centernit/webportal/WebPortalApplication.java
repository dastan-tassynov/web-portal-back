package com.centernit.webportal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableTransactionManagement
public class WebPortalApplication {

	public static void main(String[] args) {
		SpringApplication.run(WebPortalApplication.class, args);
		System.out.println("=== qPortal Backend успешно запущен на порту 8081 ===");
		System.out.println("Версия Spring Boot: " + SpringBootVersion.getVersion());
	}

}
