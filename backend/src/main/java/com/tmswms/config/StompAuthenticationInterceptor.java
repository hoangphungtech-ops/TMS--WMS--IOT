package com.tmswms.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class StompAuthenticationInterceptor implements ChannelInterceptor {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final Map<String, Set<String>> TOPIC_ROLES = Map.of(
            "/topic/iot/rfid", Set.of("ROLE_ADMIN", "ROLE_WAREHOUSE_MANAGER", "ROLE_WAREHOUSE_STAFF", "ROLE_IOT_VIEWER"),
            "/topic/iot/temperature", Set.of("ROLE_ADMIN", "ROLE_WAREHOUSE_MANAGER", "ROLE_WAREHOUSE_STAFF", "ROLE_DISPATCHER", "ROLE_IOT_VIEWER"),
            "/topic/tracking/gps", Set.of("ROLE_ADMIN", "ROLE_DISPATCHER", "ROLE_WAREHOUSE_MANAGER", "ROLE_IOT_VIEWER", "ROLE_DRIVER"),
            "/topic/alerts", Set.of("ROLE_ADMIN", "ROLE_WAREHOUSE_MANAGER", "ROLE_DISPATCHER", "ROLE_IOT_VIEWER")
    );

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public StompAuthenticationInterceptor(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (accessor.getCommand() == StompCommand.CONNECT) {
            authenticate(accessor, message);
        } else if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
            authorizeSubscription(accessor);
        } else if (accessor.getCommand() == StompCommand.SEND) {
            throw new AccessDeniedException("Client STOMP sends are not supported");
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor, Message<?> message) {
        String header = accessor.getFirstNativeHeader(AUTHORIZATION_HEADER);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new MessageDeliveryException(message, "STOMP CONNECT requires a bearer token");
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty() || !jwtService.isValid(token)) {
            throw new MessageDeliveryException(message, "STOMP CONNECT requires a valid bearer token");
        }

        UserDetails user = userDetailsService.loadUserByUsername(jwtService.extractUsername(token));
        if (!user.isEnabled()) {
            throw new MessageDeliveryException(message, "STOMP user is disabled");
        }

        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                user, null, user.getAuthorities());
        accessor.setUser(authentication);
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof Authentication authentication) || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("STOMP subscription requires authentication");
        }

        Set<String> allowedRoles = TOPIC_ROLES.get(accessor.getDestination());
        if (allowedRoles == null || authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .noneMatch(allowedRoles::contains)) {
            throw new AccessDeniedException("Not authorized to subscribe to this STOMP destination");
        }
    }
}
