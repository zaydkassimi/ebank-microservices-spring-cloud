package net.zaydkassimi.analytics_service.service;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
@Service
public class AnalyticsService {
 private final Map<String,AtomicLong> byType=new ConcurrentHashMap<>();
 private final Map<String,AtomicLong> byStatus=new ConcurrentHashMap<>();
 private final Map<String,AtomicLong> byDay=new ConcurrentHashMap<>();
 private final AtomicLong total=new AtomicLong();
 @KafkaListener(topics="credit-events",groupId="analytics-group")
 public void consume(String event){
  try{
   total.incrementAndGet();
   byType.computeIfAbsent(extract(event,"type"),k->new AtomicLong()).incrementAndGet();
   byStatus.computeIfAbsent(extract(event,"status"),k->new AtomicLong()).incrementAndGet();
   String date=extract(event,"date");
   byDay.computeIfAbsent(date.length()>=10?date.substring(0,10):"unknown",k->new AtomicLong()).incrementAndGet();
   System.out.println("Analytics event consumed: "+event);
  }catch(Exception e){System.err.println("Analytics consumption error: "+e.getMessage());}
 }
 private String extract(String json,String key){
  String marker="\""+key+"\":\""; int i=json.indexOf(marker);
  if(i<0) return "unknown"; int s=i+marker.length(); int e=json.indexOf('"',s);
  return e<0?"unknown":json.substring(s,e);
 }
 public Map<String,Object> summary(){
  Map<String,Object> m=new LinkedHashMap<>();
  m.put("totalEvents",total.get()); m.put("eventsByType",plain(byType));
  m.put("creditsByStatus",plain(byStatus)); m.put("creditsCreatedByDay",plain(byDay));
  return m;
 }
 private Map<String,Long> plain(Map<String,AtomicLong> in){Map<String,Long> o=new TreeMap<>(); in.forEach((k,v)->o.put(k,v.get())); return o;}
}
