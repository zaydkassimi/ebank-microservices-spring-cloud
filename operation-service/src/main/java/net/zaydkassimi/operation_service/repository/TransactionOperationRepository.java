package net.zaydkassimi.operation_service.repository;

import net.zaydkassimi.operation_service.entities.TransactionOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionOperationRepository extends JpaRepository<TransactionOperation, Long> {
    List<TransactionOperation> findByAccountId(String accountId);
}
