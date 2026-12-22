package net.zaydkassimi.credit_service.batch;
import net.zaydkassimi.credit_service.entities.*;
import net.zaydkassimi.credit_service.repository.CreditRequestRepository;
import org.springframework.batch.core.*;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;
import java.io.*;
import java.nio.file.*;
import java.util.*;
@Configuration
public class CreditReportBatchConfig {
 private final CreditRequestRepository repo;
 public CreditReportBatchConfig(CreditRequestRepository r){repo=r;}
 @Bean public Job creditReportJob(JobRepository jr,PlatformTransactionManager tm){
  Step step=new StepBuilder("creditReportStep",jr).tasklet((contribution,chunk)->{
   List<CreditRequest> all=repo.findAll();
   Map<CreditStatus,Long> byStatus=new EnumMap<>(CreditStatus.class);
   double total=0; long approved=0;
   for(CreditRequest c:all){byStatus.merge(c.getStatus(),1L,Long::sum); total+=c.getAmount(); if(c.getStatus()==CreditStatus.APPROVED) approved++;}
   double rate=all.isEmpty()?0:(100.0*approved/all.size());
   Path out=Paths.get("report","credit-report.csv"); Files.createDirectories(out.getParent());
   try(BufferedWriter bw=Files.newBufferedWriter(out)){
    bw.write("metric,value\n");
    bw.write("total_requests,"+all.size()+"\n");
    for(var e:byStatus.entrySet()) bw.write("status_"+e.getKey()+","+e.getValue()+"\n");
    bw.write("total_amount,"+total+"\n");
    bw.write("acceptance_rate_percent,"+rate+"\n");
   }
   System.out.println("Credit batch report written to "+out.toAbsolutePath());
   return RepeatStatus.FINISHED;
  },tm).build();
  return new JobBuilder("creditReportJob",jr).start(step).build();
 }
}
