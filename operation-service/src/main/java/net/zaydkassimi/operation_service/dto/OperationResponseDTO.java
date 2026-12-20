package net.zaydkassimi.operation_service.dto;

import lombok.*;
import net.zaydkassimi.operation_service.entities.OperationType;

import java.util.Date;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OperationResponseDTO {
    private Long id;
    private Date operationDate;
    private double amount;
    private String description;
    private OperationType type;
    private String accountId;
    private String destinationAccountId;
}
