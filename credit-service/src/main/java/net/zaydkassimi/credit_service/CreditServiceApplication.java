package net.zaydkassimi.credit_service;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
@SpringBootApplication @EnableFeignClients
public class CreditServiceApplication { public static void main(String[] a){SpringApplication.run(CreditServiceApplication.class,a);} }
