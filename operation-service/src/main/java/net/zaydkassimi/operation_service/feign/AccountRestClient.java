package net.zaydkassimi.operation_service.feign;

import net.zaydkassimi.operation_service.dto.AccountResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "EBANK-SERVICE")
public interface AccountRestClient {

    @GetMapping("/accounts/{id}")
    AccountResponseDTO getAccountById(@PathVariable String id);

    @PutMapping("/accounts/{id}/debit")
    AccountResponseDTO debitAccount(@PathVariable String id, @RequestParam double amount);

    @PutMapping("/accounts/{id}/credit")
    AccountResponseDTO creditAccount(@PathVariable String id, @RequestParam double amount);
}
