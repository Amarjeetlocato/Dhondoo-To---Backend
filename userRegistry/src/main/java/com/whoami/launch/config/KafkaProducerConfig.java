package com.whoami.launch.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class KafkaProducerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.properties.security.protocol:}")
    private String securityProtocol;

    @Value("${spring.kafka.properties.sasl.mechanism:}")
    private String saslMechanism;

    @Value("${spring.kafka.properties.sasl.jaas.config:}")
    private String saslJaasConfig;

    @Value("${spring.kafka.properties.ssl.truststore.location:}")
    private String truststoreLocation;

    @Value("${spring.kafka.properties.ssl.truststore.password:}")
    private String truststorePassword;

    @Value("${spring.kafka.properties.ssl.truststore.type:}")
    private String truststoreType;

    @Value("${spring.kafka.properties.ssl.keystore.location:}")
    private String keystoreLocation;

    @Value("${spring.kafka.properties.ssl.keystore.password:}")
    private String keystorePassword;

    @Value("${spring.kafka.properties.ssl.keystore.type:}")
    private String keystoreType;

    @Bean
    ProducerFactory<String, Object> producerFactory() {

        Map<String, Object> config = new HashMap<>();

        config.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        config.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        config.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JsonSerializer.class
        );

        if (securityProtocol != null && !securityProtocol.isBlank()) {
            config.put("security.protocol", securityProtocol);
        }
        if (saslMechanism != null && !saslMechanism.isBlank()) {
            config.put("sasl.mechanism", saslMechanism);
        }
        if (saslJaasConfig != null && !saslJaasConfig.isBlank()) {
            config.put("sasl.jaas.config", saslJaasConfig);
        }
        if (truststoreLocation != null && !truststoreLocation.isBlank()) {
            config.put("ssl.truststore.location", truststoreLocation);
        }
        if (truststorePassword != null && !truststorePassword.isBlank()) {
            config.put("ssl.truststore.password", truststorePassword);
        }
        if (truststoreType != null && !truststoreType.isBlank()) {
            config.put("ssl.truststore.type", truststoreType);
        }
        if (keystoreLocation != null && !keystoreLocation.isBlank()) {
            config.put("ssl.keystore.location", keystoreLocation);
        }
        if (keystorePassword != null && !keystorePassword.isBlank()) {
            config.put("ssl.keystore.password", keystorePassword);
        }
        if (keystoreType != null && !keystoreType.isBlank()) {
            config.put("ssl.keystore.type", keystoreType);
        }

        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    KafkaTemplate<String, Object> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}