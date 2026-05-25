package com.spring.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import com.spring.service.MyUserDetailsService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private MyUserDetailsService myUserDetailsService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(myUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                // ၁။ Static Resources (CSS, JS, Images)
                .requestMatchers("/css/**", "/js/**", "/images/**", "/fonts/**", "/doctor-photos/**", "/uploads/**").permitAll()
                
                // ၂။ Public Pages
                .requestMatchers("/", "/home", "/login", "/register", "/about", "/portal/**").permitAll()
                
                // ၃။ Doctor & Appointment Public View
                .requestMatchers("/doctors/view/**", "/doctors/doctor-image/**", "/appointment", "/doctor/**").permitAll()
                
                // ၄။ Admin Area 
                .requestMatchers("/admin/**", "/notification/**", "/review/admin/**").hasRole("ADMIN")
                .requestMatchers("/doctors/**").hasRole("ADMIN")

                // ၅။ Authenticated Users
                .requestMatchers("/appointment/save", "/review/add", "/review/save", "/review/patient/write").authenticated()
                .requestMatchers("/user-noti-list", "/appointment/history").authenticated()
                
                .anyRequest().authenticated()
            )
            .formLogin(login -> login
                .loginPage("/login")
                .usernameParameter("username")
                .successHandler((request, response, authentication) -> {
                    String username = authentication.getName();
                    
                 
                    try {
                      
                        Integer dbAdminId = jdbcTemplate.queryForObject(
                            "SELECT user_id FROM user WHERE username = ?", 
                            Integer.class, 
                            username
                        );
                        request.getSession().setAttribute("adminId", dbAdminId);
                    } catch (Exception e) {
                    
                        request.getSession().setAttribute("adminId", 1);
                    }

                    request.getSession().setAttribute("loginUser", username);
                    
                    boolean isAdmin = authentication.getAuthorities().stream()
                                      .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                    
                    if (isAdmin) {
                        response.sendRedirect("/admin");
                    } else {
                        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
                        SavedRequest savedRequest = requestCache.getRequest(request, response);
                        if (savedRequest != null) {
                            response.sendRedirect(savedRequest.getRedirectUrl());
                        } else {
                            response.sendRedirect("/home");
                        }
                    }
                })
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );

        http.authenticationProvider(authenticationProvider()); 

        return http.build();
    }
}