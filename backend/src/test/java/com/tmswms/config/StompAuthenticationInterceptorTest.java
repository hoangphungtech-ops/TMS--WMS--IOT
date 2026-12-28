package com.tmswms.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StompAuthenticationInterceptorTest {

    private JwtService jwtService;
    private UserDetailsService userDetailsService;
    private StompAuthenticationInterceptor interceptor;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        userDetailsService = mock(UserDetailsService.class);
        interceptor = new StompAuthenticationInterceptor(jwtService, userDetailsService);
    }

    @Test
    void connectRequiresValidBearerTokenAndSetsAuthenticatedPrincipal() {
        UserDetails user = User.withUsername("test-admin")
                .password("encoded")
                .roles("ADMIN")
                .build();
        when(jwtService.isValid("valid-token")).thenReturn(true);
        when(jwtService.extractUsername("valid-token")).thenReturn("test-admin");
        when(userDetailsService.loadUserByUsername("test-admin")).thenReturn(user);

        Message<?> message = connectMessage("Bearer valid-token");
        interceptor.preSend(message, null);

        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        assertEquals("test-admin", accessor.getUser().getName());
    }

    @Test
    void connectRejectsMissingOrInvalidBearerToken() {
        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage(null), null));

        when(jwtService.isValid("invalid-token")).thenReturn(false);
        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer invalid-token"), null));
    }

    @Test
    void subscriptionRequiresAuthenticationAndRoleForExactTopic() {
        Message<?> unauthenticated = subscribeMessage("/topic/alerts", null);
        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(unauthenticated, null));

        Authentication driver = authentication("DRIVER");
        assertEquals("/topic/tracking/gps",
                StompHeaderAccessor.wrap(interceptor.preSend(
                        subscribeMessage("/topic/tracking/gps", driver), null)).getDestination());

        Authentication iotViewer = authentication("IOT_VIEWER");
        assertEquals("/topic/iot/temperature",
                StompHeaderAccessor.wrap(interceptor.preSend(
                        subscribeMessage("/topic/iot/temperature", iotViewer), null)).getDestination());

        assertThrows(AccessDeniedException.class,
                () -> interceptor.preSend(subscribeMessage("/topic/iot/temperature", driver), null));

        assertThrows(AccessDeniedException.class,
                () -> interceptor.preSend(subscribeMessage("/topic/alerts", driver), null));
        assertThrows(AccessDeniedException.class,
                () -> interceptor.preSend(subscribeMessage("/topic/alerts/*", driver), null));
    }

    @Test
    void clientCannotSendMessagesToApplicationDestinations() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setDestination("/app/commands");
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(message, null));
    }

    private static Message<?> connectMessage(String authorization) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authorization != null) {
            accessor.addNativeHeader("Authorization", authorization);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private static Message<?> subscribeMessage(String destination, Authentication authentication) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        accessor.setUser(authentication);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private static Authentication authentication(String role) {
        UserDetails user = User.withUsername("test-user")
                .password("encoded")
                .roles(role)
                .build();
        return UsernamePasswordAuthenticationToken.authenticated(
                user, null, user.getAuthorities());
    }
}
