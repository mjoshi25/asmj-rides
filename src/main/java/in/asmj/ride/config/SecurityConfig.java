package in.asmj.ride.config;

import in.asmj.ride.repo.UserAccountRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authentication.DisabledException;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder();}

    @Bean UserDetailsService details(UserAccountRepository repository){
        return email -> {
            var user=repository.findByEmailIgnoreCase(email).orElseThrow(()->new UsernameNotFoundException("Account not found"));
            
if (!user.hasGrantedRole("ADMIN") && !user.isMobileVerified()) {
    throw new DisabledException("Verify your mobile first");
}

if ("SUSPENDED".equals(user.getStatus())) {
    throw new DisabledException("Account suspended");
}
            return User.withUsername(user.getEmail()).password(user.getPasswordHash()).roles(user.getGrantedRoles().toArray(String[]::new)).build();
        };
    }

    @Bean DaoAuthenticationProvider provider(UserDetailsService details,PasswordEncoder encoder){
        DaoAuthenticationProvider provider=new DaoAuthenticationProvider();
        provider.setUserDetailsService(details);provider.setPasswordEncoder(encoder);return provider;
    }

    @Bean SecurityFilterChain chain(HttpSecurity http,DaoAuthenticationProvider provider,UserAccountRepository users)throws Exception{
        http.addFilterAfter(new PasswordSessionFilter(users),org.springframework.security.web.authentication.AnonymousAuthenticationFilter.class).authenticationProvider(provider).authorizeHttpRequests(auth->auth
            .requestMatchers("/","/error","/vehicles/search","/locations/resolve","/api/routes/**","/register","/verify-mobile","/forgot-password","/reset-password","/login","/access-denied","/css/**","/js/**","/images/**","/favicon.ico","/manifest.webmanifest","/actuator/health","/actuator/health/**").permitAll()
            .requestMatchers("/admin","/admin/**").hasRole("ADMIN")
            .requestMatchers("/account","/account/**").authenticated()
            .requestMatchers("/files/**").hasAnyRole("CUSTOMER","DRIVER","FLEET_OWNER","TRAVEL_AGENT","ADMIN")
            .requestMatchers("/partner","/partner/**").hasAnyRole("DRIVER","FLEET_OWNER","TRAVEL_AGENT")
            .requestMatchers("/agent","/agent/**").hasRole("TRAVEL_AGENT")
            .requestMatchers("/fleet","/fleet/**").hasRole("FLEET_OWNER")
            .requestMatchers("/admin/rides/**","/admin/operations/**","/admin/payments/**").hasRole("ADMIN")
            .requestMatchers("/driver","/driver/**").hasAnyRole("DRIVER","FLEET_OWNER")
            .requestMatchers("/rentals/search","/rentals/book","/rentals/my-bookings","/rentals/resume-search").hasRole("CUSTOMER")
            .requestMatchers("/rentals/vouchers","/rentals/vouchers/**").hasAnyRole("FLEET_OWNER","TRAVEL_AGENT","DRIVER")
            .requestMatchers("/rentals/provider","/rentals/*/accept","/rentals/*/reject","/rentals/*/driver/reassign","/rentals/*/self-drive/complete","/rentals/*/payment/verify").hasAnyRole("FLEET_OWNER","TRAVEL_AGENT","DRIVER","ADMIN")
            .requestMatchers("/rentals/driver","/rentals/*/driver/respond","/rentals/*/journey/**").hasRole("DRIVER")
            .requestMatchers("/rentals/*/payment/report","/rentals/*/review","/rentals/*/cancel").hasRole("CUSTOMER")
            .requestMatchers("/customer","/customer/**","/rides/book","/rides/*/cancel").hasRole("CUSTOMER")
            .requestMatchers("/driver/location","/rides/*/accept","/rides/*/status","/rides/*/location","/rides/*/return/**","/rides/*/assignment/respond").hasAnyRole("DRIVER","FLEET_OWNER")
            .requestMatchers("/locations/**","/rides/estimate","/rides/available-vehicles").hasRole("CUSTOMER")
            .requestMatchers("/bills").hasAnyRole("CUSTOMER","DRIVER","FLEET_OWNER","TRAVEL_AGENT","ADMIN")
            .requestMatchers("/notifications","/notifications/**").hasAnyRole("CUSTOMER","DRIVER","FLEET_OWNER","TRAVEL_AGENT","ADMIN")
            .requestMatchers("/payments","/payments/**").hasAnyRole("CUSTOMER","DRIVER","FLEET_OWNER","TRAVEL_AGENT","ADMIN")
            .requestMatchers("/support","/support/**","/rides/*/review","/rides/*/sos","/rides/*/complaint").hasAnyRole("CUSTOMER","DRIVER","FLEET_OWNER","TRAVEL_AGENT","ADMIN")
            .anyRequest().authenticated())
            .formLogin(form->form.loginPage("/login").defaultSuccessUrl("/dashboard",true).failureUrl("/login?error").permitAll())
            .exceptionHandling(ex->ex.accessDeniedPage("/access-denied"))
            .sessionManagement(session->session.sessionFixation(fixation->fixation.migrateSession()))
            .logout(logout->logout.logoutSuccessUrl("/").permitAll());
        http.headers(headers->headers.contentTypeOptions(c->{}).frameOptions(f->f.deny())
            .referrerPolicy(r->r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
            .httpStrictTransportSecurity(hsts->hsts.includeSubDomains(true).maxAgeInSeconds(31536000)));
        return http.build();
    }
}
