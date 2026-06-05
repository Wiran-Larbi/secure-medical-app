package com.microservices.app.config;


import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.security.jwt.JwtUtils;
import com.microservices.app.security.services.impl.UserDetailsImpl;
import com.microservices.app.services.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private static final Logger logger = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);

    @Autowired
    private final UserService userService;

    @Autowired
    private final JwtUtils jwtUtils;

    @Autowired
    private final SecurityAuditLogger auditLogger;

    @Autowired
    RoleRepository roleRepository;

    @Value("${frontend.url}")
    private String frontendUrl;

    String username;

    String idAttributeKey;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        String provider = "";
        
        try {
            OAuth2AuthenticationToken oAuth2AuthenticationToken = (OAuth2AuthenticationToken) authentication;
            provider = oAuth2AuthenticationToken.getAuthorizedClientRegistrationId();
            
            logger.info("OAuth2 authentication attempt from provider: {} IP: {}", provider, ip);
            
            if ("github".equals(provider) || "google".equals(provider)) {
                DefaultOAuth2User principal = (DefaultOAuth2User) authentication.getPrincipal();
                Map<String, Object> attributes = principal.getAttributes();
                
                logger.debug("OAuth2 attributes received from provider: {}", provider);
                
                String email = null;
                Object emailObj = attributes.get("email");
                if (emailObj != null) {
                    email = emailObj.toString();
                }
                
                String name = attributes.getOrDefault("name", "").toString();
                
                if ("github".equals(provider)) {
                    username = attributes.getOrDefault("login", "").toString();
                    idAttributeKey = "id";
                    
                    // If email is null, use login@github.com as fallback
                    if (email == null || email.isEmpty()) {
                        email = username + "@github.com";
                        logger.debug("GitHub email not provided, using fallback: {}", email);
                    }
                } else if ("google".equals(provider)) {
                    if (email != null && !email.isEmpty()) {
                        username = email.split("@")[0];
                    } else {
                        username = attributes.getOrDefault("sub", "").toString();
                    }
                    idAttributeKey = "sub";
                } else {
                    username = "";
                    idAttributeKey = "id";
                }

                String finalEmail = email;
                String finalProvider = provider;
                
                userService.findByEmail(email)
                        .ifPresentOrElse(user -> {
                            logger.info("Existing user found for OAuth2 login: {} via {}", finalEmail, finalProvider);
                            DefaultOAuth2User oauthUser = new DefaultOAuth2User(
                                    List.of(new SimpleGrantedAuthority(user.getRole().getRoleName().name())),
                                    attributes,
                                    idAttributeKey
                            );
                            Authentication securityAuth = new OAuth2AuthenticationToken(
                                    oauthUser,
                                    List.of(new SimpleGrantedAuthority(user.getRole().getRoleName().name())),
                                    oAuth2AuthenticationToken.getAuthorizedClientRegistrationId()
                            );
                            SecurityContextHolder.getContext().setAuthentication(securityAuth);
                        }, () -> {
                            logger.info("Creating new user for OAuth2 login: {} via {}", finalEmail, finalProvider);
                            User newUser = new User();
                            Optional<Role> userRole = roleRepository.findRoleByRoleName(AppRole.ROLE_USER);
                            if (userRole.isPresent()) {
                                newUser.setRole(userRole.get());
                            } else {
                                throw new RuntimeException("Default role not found");
                            }
                            newUser.setEmail(finalEmail);
                            newUser.setUserName(username);
                            newUser.setSignUpMethod(oAuth2AuthenticationToken.getAuthorizedClientRegistrationId());
                            userService.registerUser(newUser);
                            logger.info("New user created successfully: {} via {}", finalEmail, finalProvider);
                            
                            DefaultOAuth2User oauthUser = new DefaultOAuth2User(
                                    List.of(new SimpleGrantedAuthority(newUser.getRole().getRoleName().name())),
                                    attributes,
                                    idAttributeKey
                            );
                            Authentication securityAuth = new OAuth2AuthenticationToken(
                                    oauthUser,
                                    List.of(new SimpleGrantedAuthority(newUser.getRole().getRoleName().name())),
                                    oAuth2AuthenticationToken.getAuthorizedClientRegistrationId()
                            );
                            SecurityContextHolder.getContext().setAuthentication(securityAuth);
                        });
            }
            this.setAlwaysUseDefaultTargetUrl(true);

            // JWT TOKEN LOGIC
            DefaultOAuth2User oauth2User = (DefaultOAuth2User) authentication.getPrincipal();
            Map<String, Object> attributes = oauth2User.getAttributes();

            // Extract email and username
            String email = (String) attributes.get("email");
            String login = (String) attributes.get("login");
            
            // Use the fallback email if GitHub didn't provide one
            if (email == null || email.isEmpty()) {
                if (login != null && !login.isEmpty()) {
                    email = login + "@github.com";
                }
            }
            
            // Find the user we just created or found
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found after OAuth2 login"));

            logger.debug("User retrieved from database: userId={}, username={}, email={}, role={}", 
                        user.getUserId(), user.getUserName(), user.getEmail(), 
                        user.getRole() != null ? user.getRole().getRoleName() : "null");

            // Create UserDetailsImpl instance
            UserDetailsImpl userDetails = new UserDetailsImpl(
                    user.getUserId(),
                    user.getUserName(),
                    user.getEmail(),
                    null,
                    user.isTwoFactorEnabled(),
                    List.of(new SimpleGrantedAuthority(user.getRole().getRoleName().name()))
            );

            // Generate JWT token
            String jwtToken = jwtUtils.generateTokenFromUsername(userDetails);

            // Log successful OAuth2 login
            auditLogger.logOAuth2Login(user.getUserName(), provider, ip);
            logger.info("OAuth2 login successful for user: {} via provider: {} from IP: {}", 
                       user.getUserName(), provider, ip);

            // Redirect to the frontend with the JWT token
            String targetUrl = UriComponentsBuilder.fromUriString(frontendUrl + "/oauth2/redirect")
                    .queryParam("token", jwtToken)
                    .build().toUriString();
            this.setDefaultTargetUrl(targetUrl);
            super.onAuthenticationSuccess(request, response, authentication);
            
        } catch (Exception e) {
            logger.error("OAuth2 authentication failed for provider {} from IP {}: {}", 
                        provider, ip, e.getMessage(), e);
            auditLogger.logSuspiciousActivity("OAuth2 authentication failure: " + e.getMessage(), ip);
            throw new ServletException("OAuth2 authentication failed", e);
        }
    }
}