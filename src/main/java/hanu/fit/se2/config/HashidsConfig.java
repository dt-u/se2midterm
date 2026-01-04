package hanu.fit.se2.config;

import org.hashids.Hashids;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HashidsConfig {

    @Bean
    public Hashids hashids() {
        return new Hashids("adbasdbasb", 10);
    }
}
