package net.zaydkassimi.credit_service.entities;
import jakarta.persistence.*;
import lombok.*;
import java.util.Date;
@Entity @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequest {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long customerId; private String accountId;
 private double amount; private int durationMonths; private double interestRate;
 private double monthlyIncome; private double monthlyPayment;
 @Enumerated(EnumType.STRING) private CreditStatus status;
 private Date createdAt; private String decisionReason;
}
