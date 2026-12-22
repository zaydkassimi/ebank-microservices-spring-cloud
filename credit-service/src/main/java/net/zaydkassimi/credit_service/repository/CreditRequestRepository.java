package net.zaydkassimi.credit_service.repository;
import net.zaydkassimi.credit_service.entities.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CreditRequestRepository extends JpaRepository<CreditRequest,Long> {
 List<CreditRequest> findByCustomerId(Long customerId);
 List<CreditRequest> findByStatus(CreditStatus status);
}
