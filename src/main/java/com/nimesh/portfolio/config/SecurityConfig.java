package com.nimesh.portfolio.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(
            auth -> auth.requestMatchers("/admin/**").hasRole("ADMIN").anyRequest().permitAll())
        .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/admin", true).permitAll())
        .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
        .headers(
            headers ->
                headers.contentSecurityPolicy(
                    csp ->
                        csp.policyDirectives(
                            "default-src 'self'; script-src 'self'; style-src 'self'; img-src"
                                + " 'self' data:; font-src 'self'; connect-src 'self';"
                                + " frame-ancestors 'none'; base-uri 'self'; form-action 'self'")));
    return http.build();
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public UserDetailsService userDetailsService(
      PasswordEncoder encoder,
      @Value("${app.admin.username}") String username,
      @Value("${app.admin.password}") String password) {
    if (password == null || password.length() < 8)
      throw new IllegalStateException("ADMIN_PASSWORD must contain at least 8 characters");
    return new InMemoryUserDetailsManager(
        User.builder()
            .username(username)
            .password(encoder.encode(password))
            .roles("ADMIN")
            .build());
  }
}
