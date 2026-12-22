package net.zaydkassimi.credit_service.service;
import net.zaydkassimi.credit_service.dto.CreditRequestDTO;
import net.zaydkassimi.credit_service.entities.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import net.zaydkassimi.credit_service.feign.*;
import net.zaydkassimi.credit_service.repository.CreditRequestRepository;
import java.util.*;
@Service @Transactional
public class CreditService {
 private final CreditRequestRepository repo; private final CustomerRestClient customers;
 private final AccountRestClient accounts; private final KafkaTemplate<String,String> kafka;
 public CreditService(CreditRequestRepository r,CustomerRestClient c,AccountRestClient a,KafkaTemplate<String,String> k){repo=r;customers=c;accounts=a;kafka=k;}
 public double monthlyPayment(double amount,int months,double annualRate){
  double r=annualRate/100.0/12.0;
  if(r==0) return amount/months;
  return amount*r/(1-Math.pow(1+r,-months));
 }
 public CreditRequest create(CreditRequestDTO dto){
  if(dto.getAmount()<=0||dto.getAmount()>500000) throw new RuntimeException("Amount must be between 1 and 500000");
  if(dto.getDurationMonths()<6||dto.getDurationMonths()>84) throw new RuntimeException("Duration must be between 6 and 84 months");
  if(dto.getInterestRate()<0||dto.getInterestRate()>20) throw new RuntimeException("Interest rate must be between 0 and 20");
  customers.getCustomerById(dto.getCustomerId());
  var account=accounts.getAccountById(dto.getAccountId());
  if(!dto.getCustomerId().equals(account.getCustomerId())) throw new RuntimeException("Account does not belong to customer");
  double monthly=monthlyPayment(dto.getAmount(),dto.getDurationMonths(),dto.getInterestRate());
  CreditRequest cr=CreditRequest.builder().customerId(dto.getCustomerId()).accountId(dto.getAccountId())
   .amount(dto.getAmount()).durationMonths(dto.getDurationMonths()).interestRate(dto.getInterestRate())
   .monthlyIncome(dto.getMonthlyIncome()).monthlyPayment(monthly).status(CreditStatus.PENDING).createdAt(new Date()).build();
  cr=repo.save(cr); publish(cr,"CREDIT_CREATED"); return cr;
 }
 public List<CreditRequest> all(){return repo.findAll();}
 public CreditRequest byId(Long id){return repo.findById(id).orElseThrow(()->new RuntimeException("Credit request not found"));}
 public List<CreditRequest> byCustomer(Long id){return repo.findByCustomerId(id);}
 public CreditRequest decide(Long id,boolean approve,String reason){
  CreditRequest cr=byId(id);
  if(cr.getStatus()!=CreditStatus.PENDING) throw new RuntimeException("Credit request already decided");
  if(approve && cr.getMonthlyIncome()>0 && cr.getMonthlyPayment()>0.4*cr.getMonthlyIncome())
   throw new RuntimeException("Monthly payment exceeds 40 percent of income");
  cr.setStatus(approve?CreditStatus.APPROVED:CreditStatus.REJECTED); cr.setDecisionReason(reason);
  cr=repo.save(cr); publish(cr,approve?"CREDIT_APPROVED":"CREDIT_REJECTED"); return cr;
 }
 private void publish(CreditRequest cr,String type){
  String event="{\"type\":\""+type+"\",\"creditId\":"+cr.getId()+",\"customerId\":"+cr.getCustomerId()
   +",\"amount\":"+cr.getAmount()+",\"status\":\""+cr.getStatus()+"\",\"date\":\""+cr.getCreatedAt().toInstant()+"\"}";
  kafka.send("credit-events",String.valueOf(cr.getId()),event);
 }
}
