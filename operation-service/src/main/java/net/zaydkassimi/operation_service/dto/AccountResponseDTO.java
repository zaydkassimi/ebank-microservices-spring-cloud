package net.zaydkassimi.operation_service.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountResponseDTO {
    private String id;
    private double balance;
    private String type;
    private Long customerId;
}
