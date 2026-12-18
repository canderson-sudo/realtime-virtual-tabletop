package org.cheeseboard.account;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Who may see what, and how logging in works. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain security(HttpSecurity http, LoginAttempts attempts) throws Exception {
        http
            .authorizeHttpRequests(rules -> rules
                // open to everyone: login/register, "who am I", invite previews, the health check
                .requestMatchers("/api/auth/**", "/api/me", "/api/invites/*", "/actuator/health").permitAll()
                // everything else under /api and the live connection needs a login
                .requestMatchers("/api/**", "/ws/**").authenticated()
                // the web page files themselves (HTML, JavaScript, pictures)
                .anyRequest().permitAll())
            // Protection against other websites sending requests as you (CSRF).
            // The page reads a token from a cookie and sends it back in a header.
            .csrf(csrf -> csrf.spa())
            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")
                .successHandler((request, response, auth) -> {
                    attempts.succeeded(request.getRemoteAddr());
                    response.setStatus(204);
                })
                .failureHandler((request, response, error) -> {
                    attempts.failed(request.getRemoteAddr());
                    response.sendError(401);
                }))
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((request, response, auth) -> response.setStatus(204)))
            // not logged in? answer 401 instead of redirecting to a login page
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(new LoginRateLimitFilter(attempts), UsernamePasswordAuthenticationFilter.class)
            // Content Security Policy: the browser may only load things from our own site
            .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                "default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; "
                + "connect-src 'self'; object-src 'none'; frame-ancestors 'none'")));
        return http.build();
    }

    /** Scrambles passwords one-way (bcrypt). Even we can't read them back. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** How Spring Security finds a user when someone logs in. */
    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return username -> users.findByUsername(username.toLowerCase())
                .map(u -> org.springframework.security.core.userdetails.User
                        .withUsername(u.getUsername())
                        .password(u.getPasswordHash())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
