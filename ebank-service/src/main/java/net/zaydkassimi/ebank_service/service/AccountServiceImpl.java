package net.zaydkassimi.ebank_service.service;

import net.zaydkassimi.ebank_service.dto.AccountRequestDTO;
import net.zaydkassimi.ebank_service.dto.AccountResponseDTO;
import net.zaydkassimi.ebank_service.dto.CustomerResponseDTO;
import net.zaydkassimi.ebank_service.entities.BankAccount;
import net.zaydkassimi.ebank_service.feign.CustomerRestClient;
import net.zaydkassimi.ebank_service.mappers.AccountMapper;
import net.zaydkassimi.ebank_service.repository.BankAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {

    private final BankAccountRepository accountRepository;
    private final CustomerRestClient customerRestClient;
    private final AccountMapper accountMapper;

    public AccountServiceImpl(BankAccountRepository accountRepository,
                              CustomerRestClient customerRestClient,
                              AccountMapper accountMapper) {
        this.accountRepository = accountRepository;
        this.customerRestClient = customerRestClient;
        this.accountMapper = accountMapper;
    }

    @Override
    public List<AccountResponseDTO> getAllAccounts() {
        return accountRepository.findAll().stream()
                .map(account -> {
                    CustomerResponseDTO customer = customerRestClient.getCustomerById(account.getCustomerId());
                    account.setCustomer(customer);
                    return accountMapper.fromAccount(account);
                })
                .collect(Collectors.toList());
    }

    @Override
    public AccountResponseDTO getAccountById(String id) {
        BankAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        CustomerResponseDTO customer = customerRestClient.getCustomerById(account.getCustomerId());
        account.setCustomer(customer);
        return accountMapper.fromAccount(account);
    }

    @Override
    public AccountResponseDTO saveAccount(AccountRequestDTO accountRequestDTO) {
        CustomerResponseDTO customer = customerRestClient.getCustomerById(accountRequestDTO.getCustomerId());
        BankAccount account = accountMapper.fromAccountRequestDTO(accountRequestDTO);
        account.setId(UUID.randomUUID().toString());
        account.setCreatedAt(new Date());
        BankAccount savedAccount = accountRepository.save(account);
        savedAccount.setCustomer(customer);
        return accountMapper.fromAccount(savedAccount);
    }

    @Override
    public AccountResponseDTO debitAccount(String id, double amount) {
        BankAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        if (account.getBalance() < amount) {
            throw new RuntimeException("Insufficient balance");
        }
        account.setBalance(account.getBalance() - amount);
        BankAccount savedAccount = accountRepository.save(account);
        savedAccount.setCustomer(customerRestClient.getCustomerById(savedAccount.getCustomerId()));
        return accountMapper.fromAccount(savedAccount);
    }

    @Override
    public AccountResponseDTO creditAccount(String id, double amount) {
        BankAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        account.setBalance(account.getBalance() + amount);
        BankAccount savedAccount = accountRepository.save(account);
        savedAccount.setCustomer(customerRestClient.getCustomerById(savedAccount.getCustomerId()));
        return accountMapper.fromAccount(savedAccount);
    }
}
