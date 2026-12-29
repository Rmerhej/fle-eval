package fr.fle.evaluations.security;

import fr.fle.evaluations.repository.UtilisateurRepository;
import fr.fle.evaluations.service.BlocageConnexion;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/webjars/**", "/css/**", "/js/**", "/favicon.ico", "/login", "/error", "/confidentialite",
                        "/actuator/health").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
            .logout(l -> l.logoutSuccessUrl("/login?deconnecte").permitAll());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UtilisateurRepository utilisateurs, BlocageConnexion blocage) {
        return identifiant -> utilisateurs.findByIdentifiant(identifiant.trim())
                .filter(u -> u.isActif())
                .map(u -> User.withUsername(u.getIdentifiant())
                        .password(u.getMotDePasse())
                        .accountLocked(blocage.estBloque(u))
                        .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException(identifiant));
    }
}
