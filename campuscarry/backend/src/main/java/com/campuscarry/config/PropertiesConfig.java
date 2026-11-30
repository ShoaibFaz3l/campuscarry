package com.campuscarry.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        JwtProperties.class,
        AppProperties.Cors.class,
        AppProperties.Otp.class,
        AppProperties.Escrow.class,
        AppProperties.Storage.class,
        AppProperties.Trust.class
})
public class PropertiesConfig {
}
