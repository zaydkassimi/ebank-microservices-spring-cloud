package net.zaydkassimi.operation_service.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DebitRequest {
    private String accountId;
    private double amount;
    private String description;
}
