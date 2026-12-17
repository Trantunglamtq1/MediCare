package com.medicare.bootstrap;

import com.medicare.identity.application.usecase.Authenticate;
import com.medicare.identity.adapter.in.security.BearerAuthenticationFilter;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;

@Configuration(proxyBeanMethods=false) @EnableWebSecurity
public class SecurityConfiguration {
    @Bean SecurityFilterChain identitySecurity(HttpSecurity http,Authenticate authenticate) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable).cors(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable).formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable).requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session->session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth->auth
                        .requestMatchers(HttpMethod.GET,"/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST,"/api/v1/auth/register","/api/v1/auth/login").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("admin")
                        .requestMatchers("/api/v1/doctor/**").hasRole("doctor")
                        .requestMatchers("/api/v1/patient/**").hasRole("patient")
                        .requestMatchers("/api/**").authenticated().anyRequest().denyAll())
                .exceptionHandling(errors->errors
                        .authenticationEntryPoint((request,response,ex)->BearerAuthenticationFilter.unauthorized(response))
                        .accessDeniedHandler((request,response,ex)->{
                            response.setStatus(403);response.setContentType("application/json");
                            response.getWriter().write("{\"code\":\"FORBIDDEN\",\"message\":\"Access denied\"}");
                        }))
                .addFilterBefore(new BearerAuthenticationFilter(authenticate),AnonymousAuthenticationFilter.class).build();
    }
}
