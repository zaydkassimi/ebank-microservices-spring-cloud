package net.zaydkassimi.ebank_service.mappers;

import net.zaydkassimi.ebank_service.dto.AccountRequestDTO;
import net.zaydkassimi.ebank_service.dto.AccountResponseDTO;
import net.zaydkassimi.ebank_service.entities.BankAccount;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {

    public AccountResponseDTO fromAccount(BankAccount account) {
        AccountResponseDTO responseDTO = new AccountResponseDTO();
        BeanUtils.copyProperties(account, responseDTO);
        return responseDTO;
    }

    public BankAccount fromAccountRequestDTO(AccountRequestDTO requestDTO) {
        BankAccount account = new BankAccount();
        BeanUtils.copyProperties(requestDTO, account);
        return account;
    }
}
