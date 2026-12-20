package net.zaydkassimi.operation_service.service;

import net.zaydkassimi.operation_service.dto.AccountResponseDTO;
import net.zaydkassimi.operation_service.dto.OperationResponseDTO;
import net.zaydkassimi.operation_service.dto.TransferRequest;
import net.zaydkassimi.operation_service.entities.OperationType;
import net.zaydkassimi.operation_service.entities.TransactionOperation;
import net.zaydkassimi.operation_service.feign.AccountRestClient;
import net.zaydkassimi.operation_service.repository.TransactionOperationRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class OperationServiceImpl implements OperationService {

    private final TransactionOperationRepository operationRepository;
    private final AccountRestClient accountRestClient;

    public OperationServiceImpl(TransactionOperationRepository operationRepository,
                                AccountRestClient accountRestClient) {
        this.operationRepository = operationRepository;
        this.accountRestClient = accountRestClient;
    }

    @Override
    public TransactionOperation debit(String accountId, double amount, String description) {
        AccountResponseDTO account = accountRestClient.getAccountById(accountId);
        if (account.getBalance() < amount) {
            throw new RuntimeException("Insufficient balance");
        }
        accountRestClient.debitAccount(accountId, amount);
        TransactionOperation operation = TransactionOperation.builder()
                .operationDate(new Date())
                .amount(amount)
                .description(description)
                .type(OperationType.DEBIT)
                .accountId(accountId)
                .build();
        return operationRepository.save(operation);
    }

    @Override
    public TransactionOperation credit(String accountId, double amount, String description) {
        accountRestClient.getAccountById(accountId);
        accountRestClient.creditAccount(accountId, amount);
        TransactionOperation operation = TransactionOperation.builder()
                .operationDate(new Date())
                .amount(amount)
                .description(description)
                .type(OperationType.CREDIT)
                .accountId(accountId)
                .build();
        return operationRepository.save(operation);
    }

    @Override
    public TransactionOperation transfer(TransferRequest request) {
        AccountResponseDTO sourceAccount = accountRestClient.getAccountById(request.getSourceAccountId());
        accountRestClient.getAccountById(request.getDestinationAccountId());
        if (sourceAccount.getBalance() < request.getAmount()) {
            throw new RuntimeException("Insufficient balance");
        }
        accountRestClient.debitAccount(request.getSourceAccountId(), request.getAmount());
        accountRestClient.creditAccount(request.getDestinationAccountId(), request.getAmount());
        TransactionOperation operation = TransactionOperation.builder()
                .operationDate(new Date())
                .amount(request.getAmount())
                .description(request.getDescription())
                .type(OperationType.TRANSFER)
                .accountId(request.getSourceAccountId())
                .destinationAccountId(request.getDestinationAccountId())
                .build();
        return operationRepository.save(operation);
    }

    @Override
    public List<OperationResponseDTO> getOperationsByAccountId(String accountId) {
        return operationRepository.findByAccountId(accountId).stream()
                .map(this::fromOperation)
                .collect(Collectors.toList());
    }

    @Override
    public OperationResponseDTO getOperationById(Long id) {
        TransactionOperation operation = operationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Operation not found"));
        return fromOperation(operation);
    }

    private OperationResponseDTO fromOperation(TransactionOperation operation) {
        OperationResponseDTO responseDTO = new OperationResponseDTO();
        BeanUtils.copyProperties(operation, responseDTO);
        return responseDTO;
    }
}
