package net.zaydkassimi.ebank_service.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountRequestDTO {
    private double balance;
    private String type;
    private Long customerId;
}
