package com.microservices.app.security;


import com.microservices.app.config.OAuth2LoginSuccessHandler;
import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.repositories.UserRepository;
import com.microservices.app.security.jwt.AuthEntryPointJwt;
import com.microservices.app.security.jwt.AuthTokenFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;


import java.time.LocalDate;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(
        prePostEnabled = true,
        securedEnabled = true,
        jsr250Enabled = true
)
public class SecurityConfig {

    @Autowired
    private AuthEntryPointJwt unauthorizedHandler;

    @Autowired
    @Lazy
    OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

    @Bean
    public AuthTokenFilter authenticationJwtTokenFilter() {
        return new AuthTokenFilter();
    }

    
    @Bean
    public PasswordEncoder passwordEncoder() {
       return new BCryptPasswordEncoder();
    }
    
    @Bean
	    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    
    @Bean
    SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception{

        // ─── CSRF CONFIGURATION ──────────────────────────────────────────────
        // CSRF Protection Strategy:
        // - ENABLE CSRF for browser-based auth (OAuth2, public endpoints with cookies)
        // - DISABLE CSRF for JWT Bearer token authenticated endpoints
        http.csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .ignoringRequestMatchers(
                        // JWT authenticated endpoints - no CSRF needed
                        "/api/auth/user",              // GET user details
                        "/api/auth/username",          // GET username
                        "/api/auth/enable-2fa",        // POST enable 2FA
                        "/api/auth/disable-2fa",       // POST disable 2FA
                        "/api/auth/verify-2fa",        // POST verify 2FA
                        "/api/auth/user/2fa-status",   // GET 2FA status
                        "/api/admin/**",               // All admin endpoints
                        "/api/notes/**",               // All note CRUD endpoints
                        "/api/data",                   // POST data endpoint
                        "/api/hello",                  // GET hello endpoint
                        "/api/audit/**",               // All audit endpoints
                        "/api/test",                        // Test endpoint
                        "/api/auth/public/signin",
                        "/api/auth/public/signup",
                        "/api/notes/**",
                        "/actuator/health"
                )
        );

        http.cors(Customizer.withDefaults());

        // ─── SECURITY HEADERS ────────────────────────────────────────────────
        http.headers(headers -> headers
                // Blocks MIME-type sniffing attacks
                .contentTypeOptions(Customizer.withDefaults())
                // Prevents clickjacking via iframes
                .frameOptions(frame -> frame.deny())
                // Prevents sensitive API responses being stored in browser cache
                .cacheControl(Customizer.withDefaults())
                // Prevents leaking URL path/query params to third-party origins
                .referrerPolicy(referrer -> referrer
                        .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)
                )
                // Restricts what resources the browser is allowed to load
                // Note: 'unsafe-inline' in style-src is a temporary concession for React
                // Replace with nonces once you move to a hardened frontend build
                .contentSecurityPolicy(csp -> csp
                        .policyDirectives(
                                "default-src 'self'; " +
                                        "script-src 'self'; " +
                                        "style-src 'self' 'unsafe-inline'; " +
                                        "img-src 'self' data: https:; " +
                                        "font-src 'self'; " +
                                        "connect-src 'self'; " +
                                        "frame-ancestors 'none'; " +
                                        "form-action 'self'; " +
                                        "base-uri 'self'; " +
                                        "object-src 'none'"
                        )
                )
                // Disables browser features your app doesn't need
                .permissionsPolicyHeader(permissions -> permissions
                        .policy(
                                "camera=(), " +
                                        "microphone=(), " +
                                        "geolocation=(), " +
                                        "payment=(), " +
                                        "usb=(), " +
                                        "magnetometer=(), " +
                                        "accelerometer=(), " +
                                        "gyroscope=()"
                        )
                )
                // Forces HTTPS for 1 year including subdomains
                // Self-signed cert is enough to enable this for dev/internal use
                // Add your domain to the HSTS preload list only when you have a CA-signed cert
                .httpStrictTransportSecurity(hsts -> hsts
                        .maxAgeInSeconds(31536000)
                        .includeSubDomains(true)
                        .preload(true)
                )
        );

        http.authorizeHttpRequests((requests) ->
                requests
                        .requestMatchers("/help").permitAll()
                        .requestMatchers("/public/**").permitAll()
                        .requestMatchers("/api/auth/public/**").permitAll()
                        .requestMatchers("/oauth2/**").permitAll()
                        .requestMatchers("/api/csrf-token").permitAll()
                        .requestMatchers("/api/test").permitAll()  // Allow test endpoint without auth
                        .requestMatchers("/actuator/health", "/actuator/prometheus").permitAll() // Allow GCLB health check and Prometheus scraping
                        .requestMatchers("/").permitAll() // Allow default GCLB health check
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(
                                "/swagger-ui/**",           
                                "/v3/api-docs/**",          
                                "/swagger-ui.html"          
                        ).permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
        ).oauth2Login(oauth2 -> {
            oauth2.successHandler(oAuth2LoginSuccessHandler);
        });

        //http.exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler));
        http.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);
        //http.formLogin(Customizer.withDefaults());
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        //http.httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public CommandLineRunner initData(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            Role userRole = roleRepository.findRoleByRoleName(AppRole.ROLE_USER)
                    .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_USER)));

            Role adminRole = roleRepository.findRoleByRoleName(AppRole.ROLE_ADMIN)
                    .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_ADMIN)));

            if (!userRepository.existsByUserName("user1")) {
                User user1 = new User("user1", "user1@example.com", passwordEncoder.encode("password1"));
                user1.setAccountNonLocked(false);
                user1.setAccountNonExpired(true);
                user1.setCredentialsNonExpired(true);
                user1.setEnabled(true);
                user1.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
                user1.setAccountExpiryDate(LocalDate.now().plusYears(1));
                user1.setTwoFactorEnabled(false);
                user1.setSignUpMethod("email");
                user1.setRole(userRole);
                userRepository.save(user1);
            }

            if (!userRepository.existsByUserName("admin")) {
                User admin = new User("admin", "admin@example.com", passwordEncoder.encode("admin"));
                admin.setAccountNonLocked(true);
                admin.setAccountNonExpired(true);
                admin.setCredentialsNonExpired(true);
                admin.setEnabled(true);
                admin.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
                admin.setAccountExpiryDate(LocalDate.now().plusYears(1));
                admin.setTwoFactorEnabled(false);
                admin.setSignUpMethod("email");
                admin.setRole(adminRole);
                userRepository.save(admin);
            }
            if (!userRepository.existsByUserName("larbi")) {
                User larbi = new User("larbi", "larbi@example.com", passwordEncoder.encode("password"));
                larbi.setAccountNonLocked(true);
                larbi.setAccountNonExpired(true);
                larbi.setCredentialsNonExpired(true);
                larbi.setEnabled(true);
                larbi.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
                larbi.setAccountExpiryDate(LocalDate.now().plusYears(1));
                larbi.setTwoFactorEnabled(false);
                larbi.setSignUpMethod("email");
                larbi.setRole(adminRole);
                userRepository.save(larbi);
            }
        };
    }
}
