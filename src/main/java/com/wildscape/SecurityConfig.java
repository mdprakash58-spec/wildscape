package com.wildscape;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new CompatiblePasswordEncoder(); }

    @Bean
    UserDetailsPasswordService passwordUpgradeService(UserRepository users) {
        return (user, newPassword) -> {
            if (!(user instanceof AppUser appUser)) throw new IllegalArgumentException("Unsupported WildScape user type");
            appUser.setPasswordHash(newPassword);
            return users.save(appUser);
        };
    }

    @Bean
    AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder,
                                                    UserDetailsPasswordService passwordUpgradeService) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setUserDetailsPasswordService(passwordUpgradeService);
        return provider;
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookiePath("/");

        http
            .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/account/**", "/api/trip-plans/**", "/api/payments/**").authenticated()
                .requestMatchers("/admin.html").hasRole("ADMIN")
                .requestMatchers("/api/health").permitAll()
                .requestMatchers("/api/auth/me").authenticated()
                .requestMatchers("/api/favorites/**", "/api/bookings/**").authenticated()
                .requestMatchers("/api/hotels/*/reservations").authenticated()
                .requestMatchers("/api/auth/**", "/api/parks/**", "/api/hotels/search", "/api/contact").permitAll()
                .requestMatchers(
                    "/", "/index.html", "/districts.html", "/park-details.html", "/booking.html",
                    "/confirmation.html", "/hotels.html", "/register.html", "/login.html", "/contact.html",
                    "/trip-ready.html", "/payment.html", "/trip-plans.html", "/account.html",
                    "/site.css", "/site.js", "/account.js",
                    "/style.css", "/districts.css", "/park-details.css",
                    "/script.js", "/districts.js", "/backend.js", "/auth.js", "/booking.js",
                    "/confirmation.js", "/hotels.js", "/admin.js", "/contact.js",
                    "/trip-ready.js", "/payment.js", "/trip-plans.js", "/background.mp4"
                ).permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":\"success\",\"message\":\"Login successful.\"}");
                })
                .failureHandler((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":\"error\",\"message\":\"Email or password is incorrect.\"}");
                }))
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((request, response, authentication) -> {
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":\"success\",\"message\":\"Logged out.\"}");
                }))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":\"error\",\"message\":\"Please log in to continue.\"}");
                })
                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"status\":\"error\",\"message\":\"You do not have permission to do that.\"}");
                }));
        return http.build();
    }
}
