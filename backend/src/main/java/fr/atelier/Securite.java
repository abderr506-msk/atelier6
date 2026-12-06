package fr.atelier;

import java.time.Instant;
import java.util.List;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
class Securite {
    @Bean
    PasswordEncoder motsDePasse() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecretKey cleJwt() throws java.security.NoSuchAlgorithmException {
        KeyGenerator generateur = KeyGenerator.getInstance("HmacSHA256");
        generateur.init(256);
        return generateur.generateKey();
    }

    @Bean
    JwtEncoder encodeurJwt(SecretKey cleJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cleJwt));
    }

    @Bean
    JwtDecoder decodeurJwt(SecretKey cleJwt) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(cleJwt).build();
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer("atelier6"));
        return decodeur;
    }

    @Bean
    SecurityFilterChain routes(HttpSecurity http, CompteService comptes) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers(new AntPathRequestMatcher("/api/connexion", "POST")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/graphql")).hasRole("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/profil", "GET")).authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                    Profil profil = comptes.profil(Long.parseLong(token.getSubject()));
                    if (profil == null) throw new InvalidBearerTokenException("Compte introuvable.");
                    return new JwtAuthenticationToken(token,
                            List.of(new SimpleGrantedAuthority("ROLE_" + profil.role())));
                })))
                .build();
    }

    static String jeton(JwtEncoder encodeur, long id) {
        Instant maintenant = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("atelier6").subject(Long.toString(id))
                .issuedAt(maintenant).expiresAt(maintenant.plusSeconds(3600)).build();
        return encodeur.encode(JwtEncoderParameters.from(
                JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
