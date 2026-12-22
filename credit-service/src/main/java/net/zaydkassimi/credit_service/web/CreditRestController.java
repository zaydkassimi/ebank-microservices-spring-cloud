package net.zaydkassimi.credit_service.web;
import net.zaydkassimi.credit_service.dto.CreditRequestDTO;
import net.zaydkassimi.credit_service.entities.CreditRequest;
import net.zaydkassimi.credit_service.service.CreditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/credits")
public class CreditRestController {
 private final CreditService service;
 public CreditRestController(CreditService s){service=s;}
 @PostMapping @PreAuthorize("hasAnyRole('CLIENT','AGENT','ADMIN','USER')")
 public CreditRequest create(@RequestBody CreditRequestDTO dto){return service.create(dto);}
 @GetMapping public List<CreditRequest> all(){return service.all();}
 @GetMapping("/{id}") public CreditRequest byId(@PathVariable Long id){return service.byId(id);}
 @GetMapping("/customer/{customerId}") public List<CreditRequest> byCustomer(@PathVariable Long customerId){return service.byCustomer(customerId);}
 @PutMapping("/{id}/approve") @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
 public CreditRequest approve(@PathVariable Long id,@RequestParam(required=false) String reason){return service.decide(id,true,reason);}
 @PutMapping("/{id}/reject") @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
 public CreditRequest reject(@PathVariable Long id,@RequestParam(required=false) String reason){return service.decide(id,false,reason);}
}
