package com.school.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;

/**
 * Wires the AMQP layer for audit:
 * <ul>
 *   <li>A shared {@link Jackson2JsonMessageConverter} so publishers and listeners exchange JSON
 *       maps regardless of the producer's runtime type ({@code Map.of}, {@code HashMap}, ...).
 *   <li>A {@link RabbitTemplate} preconfigured with that converter.
 *   <li>A {@link SimpleRabbitListenerContainerFactory} so {@code @RabbitListener} methods receive
 *       deserialized payloads.
 *   <li>The {@code school.audit} topic exchange declaration.
 *   <li>An {@link AuditPublisher} bean named after {@code spring.application.name}.
 * </ul>
 * Active only when {@code RabbitTemplate} is on the classpath (i.e. {@code spring-boot-starter-amqp}
 * is a dependency of the importing module).
 */
@AutoConfiguration
@ConditionalOnClass(RabbitTemplate.class)
public class AuditAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MessageConverter auditMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        // Ignore the producer's __TypeId__ header — let Jackson pick the target type from the
        // listener method signature (typically Map<String, Object>). Without this, listeners
        // crash when the producer sent a Map.of() (java.util.ImmutableCollections$MapN).
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    @Bean
    @ConditionalOnMissingBean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        return template;
    }

    @Bean
    @ConditionalOnMissingBean(name = "rabbitListenerContainerFactory")
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory,
            MessageConverter converter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setMessageConverter(converter);
        return factory;
    }

    @Bean
    public TopicExchange schoolAuditExchange() {
        return new TopicExchange(AuditPublisher.EXCHANGE, true, false);
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.application", name = "name")
    public AuditPublisher auditPublisher(RabbitTemplate rabbitTemplate,
                                         ObjectMapper objectMapper,
                                         @Value("${spring.application.name}") String serviceName) {
        return new AuditPublisher(rabbitTemplate, objectMapper, normalize(serviceName));
    }

    /** Strip the conventional {@code -service} suffix to keep routing keys short. */
    private static String normalize(String serviceName) {
        if (serviceName == null) return "unknown";
        return serviceName.toLowerCase().replaceFirst("-service$", "");
    }
}