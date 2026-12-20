package net.zaydkassimi.ebank_service.service;

import net.zaydkassimi.ebank_service.dto.AccountRequestDTO;
import net.zaydkassimi.ebank_service.dto.AccountResponseDTO;

import java.util.List;

public interface AccountService {
    List<AccountResponseDTO> getAllAccounts();
    AccountResponseDTO getAccountById(String id);
    AccountResponseDTO saveAccount(AccountRequestDTO accountRequestDTO);
    AccountResponseDTO debitAccount(String id, double amount);
    AccountResponseDTO creditAccount(String id, double amount);
}
