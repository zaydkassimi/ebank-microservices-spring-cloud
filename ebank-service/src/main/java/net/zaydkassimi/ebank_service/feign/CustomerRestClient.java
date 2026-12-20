package net.zaydkassimi.ebank_service.feign;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import net.zaydkassimi.ebank_service.dto.CustomerResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "CUSTOMER-SERVICE")
public interface CustomerRestClient {

    @GetMapping("/customers/{id}")
    @CircuitBreaker(name = "customerService", fallbackMethod = "getDefaultCustomer")
    CustomerResponseDTO getCustomerById(@PathVariable Long id);

    default CustomerResponseDTO getDefaultCustomer(Long id, Exception exception) {
        return CustomerResponseDTO.builder()
                .id(id)
                .name("Not Available")
                .email("Not Available")
                .build();
    }
}
