package com.atvp.ai;

import com.atvp.kernel.web.CorrelationIdFilter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AiServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiServiceApplication.class, args);
    }

    // InternalApiKeyFilter is a @Component (needs constructor injection of the
    // internal API key), so Spring Boot auto-registers it as a servlet filter
    // already - it must NOT also be wrapped in a manual FilterRegistrationBean
    // here, or it would run twice per request.
    @Bean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilter() {
        FilterRegistrationBean<CorrelationIdFilter> registration = new FilterRegistrationBean<>(new CorrelationIdFilter());
        registration.setOrder(0);
        return registration;
    }
}

