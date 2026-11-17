
package ao.co.nzoji.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import ao.co.nzoji.security.PasswordChangeRequiredFilter;
import jakarta.servlet.DispatcherType;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    
        @Bean
        public SecurityFilterChain securityFilterChain(
                HttpSecurity http,
                JwtAuthenticationConverter jwtAuthenticationConverter,
                PasswordChangeRequiredFilter passwordChangeRequiredFilter
        ) throws Exception {

        http
            // Desactivar CSRF para a API REST
            .csrf(csrf -> csrf.disable())

            // Activar CORS
            .cors(cors ->
                cors.configurationSource(corsConfigurationSource())
            )

            // API sem sessão
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())

            // Activar autenticação JWT
            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                )
            )

            
        .authorizeHttpRequests(auth -> auth

            // Requisições preflight
            .requestMatchers(
                HttpMethod.OPTIONS, "/**"
            ).permitAll()

            .dispatcherTypeMatchers(
                DispatcherType.ERROR
            ).permitAll()

            // Registo e autenticação públicos
            .requestMatchers(
                HttpMethod.POST,
                "/api/auth/register/student",
                "/api/auth/register/company",
                "/api/auth/login",
                "/api/auth/forgot-password",
                "/api/auth/reset-password"
            ).permitAll()

            // Administrador
            .requestMatchers("/api/admin/**")
                .hasRole("ADMIN")

            // Extensão
            .requestMatchers("/api/extension/**")
                .hasRole("EXTENSION")

            // Estudante
            .requestMatchers("/api/students/**")
                .hasRole("STUDENT")

            // Informação pública: apenas empresas aprovadas e logótipos.
            .requestMatchers(HttpMethod.GET,
                "/api/public/companies", "/api/companies/*/logo").permitAll()

            // Endpoints da empresa
            .requestMatchers("/api/companies/**")
                .hasRole("COMPANY")
            // Endpoints da extensão
            .requestMatchers("/api/extension/**").hasRole("EXTENSION")

            // Notificações partilhadas pelos quatro perfis
            .requestMatchers("/api/notifications/**")
                .authenticated()

            // Alteração de palavra-passe
            .requestMatchers(
                HttpMethod.POST,
                "/api/auth/change-password"
            ).authenticated()

            // Todos os restantes endpoints exigem login
            .anyRequest().authenticated()
        );


            http.addFilterAfter(
                passwordChangeRequiredFilter,
                BearerTokenAuthenticationFilter.class
            );


        return http.build();
    }


    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<
            PasswordChangeRequiredFilter> passwordChangeFilterRegistration(
            PasswordChangeRequiredFilter filter) {

        var registration =
            new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            List<String> roles =
                    jwt.getClaimAsStringList("roles");

            if (roles == null) {
                return List.<GrantedAuthority>of();
            }

            return roles.stream()
                    .map(role -> (GrantedAuthority)
                        new SimpleGrantedAuthority("ROLE_" + role)
                    )
                    .toList();
        });

        return converter;
    }


    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        // Origem permitida
        configuration.setAllowedOrigins(
            List.of("http://localhost:4200")
        );

        // Métodos HTTP permitidos
        configuration.setAllowedMethods(
            List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
            )
        );

        // Cabeçalhos permitidos
        configuration.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
            "/**",
            configuration
        );

        return source;
    }
}
