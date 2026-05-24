package infra3.containerapp.controller;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class VisitController {

    private final StringRedisTemplate redis;

    public VisitController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @GetMapping("/visits")
    public String visits(Model model) {
        String val = redis.opsForValue().get("api_requests");
        long count = val == null ? 0 : Long.parseLong(val);
        model.addAttribute("visits", count);
        return "visits";
    }
}
