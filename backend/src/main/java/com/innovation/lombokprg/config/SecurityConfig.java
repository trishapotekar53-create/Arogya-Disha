package com.innovation.lombokprg.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.innovation.lombokprg.service.CustomUserDetailsService;

@EnableMethodSecurity
@Configuration
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtFilter;

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider();

        provider.setUserDetailsService(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());

        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http
    ) throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                        HttpMethod.OPTIONS,
                        "/**"
                ).permitAll()

                // Existing SockJS endpoint
                .requestMatchers(
                        "/ws/screening",
                        "/ws/screening/**"
                ).permitAll()

                // Public login and registration
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/login",
                        "/api/users"
                ).permitAll()

                // Facility staff administration: Admin only
                .requestMatchers(
                        "/api/admin/facility-staff/**"
                ).hasRole("ADMIN")

                // Facility staff: own staff endpoints
                .requestMatchers(
                        "/api/facility-staff/**"
                ).hasRole("FACILITY_STAFF")

                // User management
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/users",
                        "/api/users/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/users/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/users/**"
                ).hasRole("ADMIN")

                // Analytics
                .requestMatchers(
                        "/api/analytics/**"
                ).hasRole("ADMIN")

                // Hospital management
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/hospitals"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/hospitals/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/hospitals/**"
                ).hasRole("ADMIN")

                // Existing resource APIs
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/resources"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/resources/**"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/resources/**"
                ).hasRole("ADMIN")

                // Patient management
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/patients"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/patients/**"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/patients/**"
                ).hasRole("ADMIN")

                // ASHA APIs
                .requestMatchers(
                        "/api/asha/**"
                ).hasRole("ASHA")

                // User's own profile
                .requestMatchers(
                        "/api/me/**"
                ).hasAnyRole(
                        "CITIZEN",
                        "USER",
                        "ASHA",
                        "ADMIN",
                        "FACILITY_STAFF"
                )

                // Appointment management
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/appointments"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/appointments"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/appointments/**"
                ).hasAnyRole("ADMIN", "ASHA")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/appointments/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        "/api/userappointments/**"
                ).hasAnyRole(
                        "CITIZEN",
                        "USER",
                        "ASHA",
                        "ADMIN"
                )

                // Care coordination
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/care/appointments"
                ).hasAnyRole("ASHA", "ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/care/referrals"
                ).hasRole("ASHA")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/care/referrals/**/status"
                ).hasAnyRole("ASHA", "ADMIN")

                .requestMatchers(
                        "/api/care/**"
                ).hasAnyRole(
                        "CITIZEN",
                        "USER",
                        "ASHA",
                        "ADMIN"
                )

                // Bottleneck APIs
                .requestMatchers(
                        "/api/bottleneck/**"
                ).hasAnyRole(
                        "CITIZEN",
                        "USER",
                        "ASHA",
                        "ADMIN"
                )

                // Existing operational resource reads
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/resources",
                        "/api/resources/**"
                ).authenticated()

                // Everything else requires authentication
                .anyRequest().authenticated()
            )
            .addFilterBefore(
                    jwtFilter,
                    UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}