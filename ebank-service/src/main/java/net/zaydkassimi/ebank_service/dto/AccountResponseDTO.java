package net.zaydkassimi.ebank_service.dto;

import lombok.*;

import java.util.Date;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountResponseDTO {
    private String id;
    private Date createdAt;
    private double balance;
    private String type;
    private Long customerId;
    private CustomerResponseDTO customer;
}
