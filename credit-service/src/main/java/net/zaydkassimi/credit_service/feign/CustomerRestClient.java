package net.zaydkassimi.credit_service.feign;
import net.zaydkassimi.credit_service.dto.CustomerResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="CUSTOMER-SERVICE")
public interface CustomerRestClient { @GetMapping("/customers/{id}") CustomerResponseDTO getCustomerById(@PathVariable Long id); }
