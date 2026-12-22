package net.zaydkassimi.credit_service.feign;
import net.zaydkassimi.credit_service.dto.AccountResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="EBANK-SERVICE")
public interface AccountRestClient { @GetMapping("/accounts/{id}") AccountResponseDTO getAccountById(@PathVariable String id); }
