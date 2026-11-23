package io.github.hichambenhsine.order.security;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FeignInterceptorTest {

    private final FeignInterceptor interceptor = new FeignInterceptor();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void applyShouldAttachBearerTokenWhenJwtAuthenticationPresent() {
        Jwt jwt = Jwt.withTokenValue("test-token-value")
                .header("alg", "none")
                .subject("user1")
                .claim("realm_access", Map.of("roles", List.of("user")))
                .build();
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers().get("Authorization")).containsExactly("Bearer test-token-value");
    }

    @Test
    void applyShouldNotAttachHeaderWhenNoAuthentication() {
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers()).doesNotContainKey("Authorization");
    }
}
