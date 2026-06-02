package com.school.common.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.common.security.AuthenticatedUser;
import com.school.common.util.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Publishes audit events to the shared {@code school.audit} topic exchange.
 * <p>
 * The user-service persists everything that lands on this exchange. Every
 * microservice should inject this publisher and call {@link #record} after
 * mutations the operator should be able to trace later.
 * <p>
 * Routing key convention: {@code audit.<service-name>} (e.g. {@code audit.student}).
 */
@Slf4j
public class AuditPublisher {

    public static final String EXCHANGE = "school.audit";

    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper;
    private final String serviceName;

    @Value("${spring.rabbitmq.host:}")
    private String rabbitHost;

    public AuditPublisher(RabbitTemplate rabbit, ObjectMapper mapper, String serviceName) {
        this.rabbit = rabbit;
        this.mapper = mapper;
        this.serviceName = serviceName;
    }

    /**
     * Records a domain-level audit event.
     *
     * @param action     short upper-snake-case verb (e.g. {@code STUDENT_CREATED})
     * @param entityType business entity name (e.g. {@code Student})
     * @param entityId   id of the entity, or {@code null}
     * @param before     state before the mutation, or {@code null} for creations
     * @param after      state after the mutation, or {@code null} for deletions
     */
    public void record(String action, String entityType, String entityId,
                       Object before, Object after) {
        AuthenticatedUser actor = currentUser();

        Map<String, Object> details = new HashMap<>();
        if (actor != null) {
            details.put("email", actor.getEmail());
            details.put("fullName", actor.getFullName());
        }
        details.put("entityType", entityType);
        details.put("entityId", entityId);
        details.put("oldValue", toJson(before));
        details.put("newValue", toJson(after));

        Map<String, Object> event = new HashMap<>();
        event.put("type", action);
        event.put("source", serviceName);
        event.put("userId", actor == null || actor.getId() == null ? null : actor.getId().toString());
        event.put("ipAddress", RequestContext.clientIp());
        event.put("userAgent", RequestContext.userAgent());
        event.put("details", details);
        event.put("timestamp", Instant.now().toString());

        publish("audit." + serviceName, event);
    }

    private void publish(String routingKey, Map<String, Object> event) {
        if (rabbitHost == null || rabbitHost.isBlank()) {
            log.debug("[audit:{}] {}", serviceName, event);
            return;
        }
        try {
            rabbit.convertAndSend(EXCHANGE, routingKey, event);
        } catch (Exception ex) {
            // Auditing must never break the business flow.
            log.warn("Failed to publish audit event {}: {}", event.get("type"), ex.getMessage());
        }
    }

    private static AuthenticatedUser currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return auth.getPrincipal() instanceof AuthenticatedUser u ? u : null;
    }

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "\"<unserializable>\"";
        }
    }

    public static UUID safeUuid(String raw) {
        if (raw == null) return null;
        try { return UUID.fromString(raw); } catch (IllegalArgumentException e) { return null; }
    }
}