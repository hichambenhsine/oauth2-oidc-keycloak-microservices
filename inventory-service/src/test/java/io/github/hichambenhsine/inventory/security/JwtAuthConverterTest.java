package io.github.hichambenhsine.inventory.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthConverterTest {

    private final JwtAuthConverter converter = new JwtAuthConverter();

    @Test
    void convertShouldMapRealmRolesToRoleAuthorities() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("user2")
                .claim("preferred_username", "user2")
                .claim("realm_access", Map.of("roles", List.of("user", "admin")))
                .build();

        var authentication = converter.convert(jwt);

        Set<String> authorities = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .collect(Collectors.toSet());

        assertThat(authentication.getName()).isEqualTo("user2");
        assertThat(authorities).containsExactlyInAnyOrder("ROLE_user", "ROLE_admin");
    }

    @Test
    void convertShouldReturnEmptyAuthoritiesWhenRealmAccessMissing() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("user1")
                .claim("preferred_username", "user1")
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication.getAuthorities()).isEmpty();
    }
}
