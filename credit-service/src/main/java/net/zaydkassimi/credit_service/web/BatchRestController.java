package net.zaydkassimi.credit_service.web;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.nio.file.*;
import java.util.*;
@RestController @RequestMapping("/batch")
public class BatchRestController {
 private final JobLauncher launcher; private final Job creditReportJob;
 public BatchRestController(JobLauncher l,Job j){launcher=l;creditReportJob=j;}
 @PostMapping("/credit-report") @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
 public Map<String,Object> run() throws Exception {
  JobParameters p=new JobParametersBuilder().addLong("time",System.currentTimeMillis()).toJobParameters();
  JobExecution e=launcher.run(creditReportJob,p);
  return Map.of("status",e.getStatus().toString(),"report","report/credit-report.csv");
 }
 @GetMapping("/credit-report") public String report() throws Exception {
  Path f=Paths.get("report","credit-report.csv");
  return Files.exists(f)?Files.readString(f):"No report yet, run POST /batch/credit-report";
 }
}
