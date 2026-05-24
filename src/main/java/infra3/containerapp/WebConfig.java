package infra3.containerapp;

import jakarta.servlet.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class WebConfig implements Filter {

    private final StringRedisTemplate redis;

    public WebConfig(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        redis.opsForValue().increment("api_requests");
        chain.doFilter(request, response);
    }
}
