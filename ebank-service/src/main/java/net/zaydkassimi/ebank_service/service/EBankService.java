package net.zaydkassimi.ebank_service.service;

import net.zaydkassimi.ebank_service.dto.AccountRequestDTO;
import net.zaydkassimi.ebank_service.dto.AccountResponseDTO;
import net.zaydkassimi.ebank_service.entities.BankAccount;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class EBankService {

    private final AccountService accountService;

    public EBankService(AccountService accountService) {
        this.accountService = accountService;
    }

    @Tool(description = "Get all bank accounts")
    public List<AccountResponseDTO> getAllBankAccounts() {
        return accountService.getAllAccounts();
    }

    @Tool(description = "Get bank account by ID")
    public AccountResponseDTO getBankAccountById(@ToolParam(description = "The bank account ID") String id) {
        return accountService.getAccountById(id);
    }

    @Tool(description = "Save a new bank account with balance, type, and customerId")
    public AccountResponseDTO save(@ToolParam(description = "BankAccount object with balance, type, and customerId") BankAccount bankAccount) {
        return accountService.saveAccount(AccountRequestDTO.builder()
                .balance(bankAccount.getBalance())
                .type(bankAccount.getType())
                .customerId(bankAccount.getCustomerId())
                .build());
    }
}
