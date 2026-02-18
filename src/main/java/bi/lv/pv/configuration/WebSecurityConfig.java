package bi.lv.pv.configuration;

import bi.lv.pv.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class WebSecurityConfig {

    @Autowired
    private Environment env;

    private static final Profiles securedProfiles = Profiles.of("localhost", "dev", "client_test", "client_prod");

    @Bean
    public AuthenticationManager authenticationManager(){
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(new UserService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return new ProviderManager(authProvider);
    }

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf().ignoringRequestMatchers("/api/**")
                .and()
                .authorizeHttpRequests((authz) -> authz
                        .requestMatchers("/resources/**").permitAll()
                        .requestMatchers("/forgot-password/**").permitAll()
                        .requestMatchers("/reset-password").permitAll()
                        .requestMatchers("/api/**").permitAll()
                        .requestMatchers("/swagger", "/swagger-ui/**", "/openapi", "/openapi/**").permitAll()
                        .anyRequest().authenticated()
                );

        if (env.acceptsProfiles(securedProfiles)) {
            http
                    .formLogin(form -> form
                            .loginPage("/login")
                            .permitAll()
                            .defaultSuccessUrl("/")
                            .failureUrl("/login-error")
                    )
                    .logout(logout -> logout
                            .permitAll()
                            .logoutSuccessUrl("/login"));
        } else {
            http
                    .formLogin(AbstractHttpConfigurer::disable)
                    .logout(AbstractHttpConfigurer::disable);
        }

        return http.build();
    }
}
