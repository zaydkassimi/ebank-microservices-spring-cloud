package net.zaydkassimi.operation_service.web;

import net.zaydkassimi.operation_service.dto.OperationResponseDTO;
import net.zaydkassimi.operation_service.dto.TransferRequest;
import net.zaydkassimi.operation_service.entities.TransactionOperation;
import net.zaydkassimi.operation_service.service.OperationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class OperationRestController {

    private final OperationService operationService;

    public OperationRestController(OperationService operationService) {
        this.operationService = operationService;
    }

    @PostMapping("/operations/debit/{accountId}")
    public TransactionOperation debit(@PathVariable String accountId,
                                      @RequestParam double amount,
                                      @RequestParam String description) {
        return operationService.debit(accountId, amount, description);
    }

    @PostMapping("/operations/credit/{accountId}")
    public TransactionOperation credit(@PathVariable String accountId,
                                       @RequestParam double amount,
                                       @RequestParam String description) {
        return operationService.credit(accountId, amount, description);
    }

    @PostMapping("/operations/transfer/{clientId}")
    public TransactionOperation transfer(@PathVariable String clientId,
                                         @RequestBody TransferRequest request) {
        request.setClientId(clientId);
        return operationService.transfer(request);
    }

    @GetMapping("/operations/account/{accountId}")
    public List<OperationResponseDTO> getOperationsByAccountId(@PathVariable String accountId) {
        return operationService.getOperationsByAccountId(accountId);
    }

    @GetMapping("/operations/{id}")
    public OperationResponseDTO getOperationById(@PathVariable Long id) {
        return operationService.getOperationById(id);
    }
}
