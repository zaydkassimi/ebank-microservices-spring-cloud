package net.zaydkassimi.credit_service.dto;
import lombok.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequestDTO { private Long customerId; private String accountId; private double amount; private int durationMonths; private double interestRate; private double monthlyIncome; }
