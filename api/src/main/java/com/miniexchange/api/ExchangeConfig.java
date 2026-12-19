package com.miniexchange.api;

import com.miniexchange.api.matching.MatchingEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class ExchangeConfig {

    /** All exchange times are UTC. A Clock bean lets tests use a fixed time. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    MatchingEngine matchingEngine() {
        return new MatchingEngine();
    }
}
