package net.zaydkassimi.operation_service.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TransferRequest {
    private String clientId;
    private String sourceAccountId;
    private String destinationAccountId;
    private double amount;
    private String description;
}
