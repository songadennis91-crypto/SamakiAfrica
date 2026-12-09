package africa.samaki.marketplace.config;

import africa.samaki.marketplace.security.CustomAuthenticationSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomAuthenticationSuccessHandler successHandler;

    public SecurityConfig(CustomAuthenticationSuccessHandler successHandler) {
        this.successHandler = successHandler;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/signup",
                    "/login",
                    "/login/2fa",
                    "/forgot-password",
                    "/manifest.webmanifest",
                    "/sw.js",
                    "/icons/**",
                    "/downloads/**",
                    "/reset-password",
                    "/listings",
                    "/listings/{id:[0-9]+}",
                    "/subscriptions",
                    "/privacy-policy",
                    "/uploads/**",
                    "/media/file/**",
                    "/about",
                    "/faq",
                    "/contact",
                    "/terms",
                    "/policies",
                    "/seller-guidelines",
                    "/buyer-protection",
                    "/delivery-policy",
                    "/refund-policy",
                    "/payments/api/callback",
                    "/payments/api/daraja-callback",
                    "/api/**",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/favicon.ico"
                ).permitAll()
                // Confidential platform financial control for Owner, Admin & Developer
                .requestMatchers("/admin/financial-control/**").hasAnyRole("OWNER", "ADMIN", "SYSTEM_DEVELOPER")
                // Admin operational console (verification, disputes, reconciliation)
                .requestMatchers("/admin/operations/**").hasAnyRole("OWNER", "ADMIN", "SYSTEM_DEVELOPER")
                // Owner exclusive administrator provisioning & role permissions
                .requestMatchers("/admin/security/manage-admins/**").hasRole("OWNER")
                // Owner & System Developer security administration
                .requestMatchers("/admin/security/**").hasAnyRole("OWNER", "SYSTEM_DEVELOPER")
                .anyRequest().authenticated()
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/payments/api/callback", "/payments/api/daraja-callback")
            )
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(successHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .permitAll()
            );
        return http.build();
    }
}
