package net.zaydkassimi.analytics_service.web;
import net.zaydkassimi.analytics_service.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/analytics")
public class AnalyticsRestController {
 private final AnalyticsService service;
 public AnalyticsRestController(AnalyticsService s){service=s;}
 @GetMapping("/summary") public Map<String,Object> summary(){return service.summary();}
}
