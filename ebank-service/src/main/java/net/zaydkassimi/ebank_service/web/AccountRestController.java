package net.zaydkassimi.ebank_service.web;

import net.zaydkassimi.ebank_service.dto.AccountRequestDTO;
import net.zaydkassimi.ebank_service.dto.AccountResponseDTO;
import net.zaydkassimi.ebank_service.service.AccountService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class AccountRestController {

    private final AccountService accountService;

    public AccountRestController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/accounts")
    public List<AccountResponseDTO> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    @GetMapping("/accounts/{id}")
    public AccountResponseDTO getAccountById(@PathVariable String id) {
        return accountService.getAccountById(id);
    }

    @PostMapping("/accounts")
    public AccountResponseDTO saveAccount(@RequestBody AccountRequestDTO accountRequestDTO) {
        return accountService.saveAccount(accountRequestDTO);
    }

    @PutMapping("/accounts/{id}/debit")
    public AccountResponseDTO debitAccount(@PathVariable String id, @RequestParam double amount) {
        return accountService.debitAccount(id, amount);
    }

    @PutMapping("/accounts/{id}/credit")
    public AccountResponseDTO creditAccount(@PathVariable String id, @RequestParam double amount) {
        return accountService.creditAccount(id, amount);
    }
}
