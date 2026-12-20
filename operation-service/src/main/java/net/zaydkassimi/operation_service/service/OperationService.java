package net.zaydkassimi.operation_service.service;

import net.zaydkassimi.operation_service.dto.OperationResponseDTO;
import net.zaydkassimi.operation_service.dto.TransferRequest;
import net.zaydkassimi.operation_service.entities.TransactionOperation;

import java.util.List;

public interface OperationService {
    TransactionOperation debit(String accountId, double amount, String description);
    TransactionOperation credit(String accountId, double amount, String description);
    TransactionOperation transfer(TransferRequest request);
    List<OperationResponseDTO> getOperationsByAccountId(String accountId);
    OperationResponseDTO getOperationById(Long id);
}
