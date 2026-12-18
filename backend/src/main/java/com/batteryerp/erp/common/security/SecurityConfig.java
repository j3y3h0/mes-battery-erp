package com.batteryerp.erp.common.security;

import com.batteryerp.erp.common.error.ErrorCode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JwtService jwtService, SecurityErrorWriter errorWriter, Environment environment)
            throws Exception {
        boolean local = environment.matchesProfiles("local");
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/api/auth/**", "/actuator/health", "/actuator/info")
                            .permitAll();
                    if (local) {
                        auth.requestMatchers("/h2-console/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                                .permitAll();
                    }
                    auth.requestMatchers("/api/audit-logs/**").hasRole(AppRole.ADMIN.name());
                    auth.requestMatchers(HttpMethod.POST, "/api/stock-adjustments")
                            .hasAnyRole(AppRole.ADMIN.name(), AppRole.WAREHOUSE.name());
                    auth.requestMatchers(
                                    "/api/sales-orders",
                                    "/api/sales-orders/**",
                                    "/api/shipment-orders",
                                    "/api/shipment-orders/**")
                            .hasAnyRole(AppRole.ADMIN.name(), AppRole.SALES.name());
                    auth.requestMatchers(HttpMethod.GET, "/api/**").authenticated();
                    auth.requestMatchers("/api/**").hasRole(AppRole.ADMIN.name());
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(handler -> handler.authenticationEntryPoint(
                                (request, response, exception) -> errorWriter.write(response, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler(
                                (request, response, exception) -> errorWriter.write(response, ErrorCode.FORBIDDEN)))
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtService, errorWriter),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
