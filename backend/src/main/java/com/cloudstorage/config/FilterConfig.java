package com.cloudstorage.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterConfig {
    
    @Bean
    public RateLimitingFilter rateLimitingFilter(RateLimiter rateLimiter) {
        return new RateLimitingFilter(rateLimiter);
    }
    
    @Bean
    public FilterRegistrationBean<RateLimitingFilter> registerRateLimitingFilter(RateLimitingFilter filter) {
        FilterRegistrationBean<RateLimitingFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(filter);
        registrationBean.addUrlPatterns("/api/*");
        registrationBean.setOrder(1);
        registrationBean.setName("rateLimitingFilter");
        return registrationBean;
    }
}
