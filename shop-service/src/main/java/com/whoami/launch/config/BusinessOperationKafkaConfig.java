
package com.whoami.launch.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;

@Configuration
public class BusinessOperationKafkaConfig {

    private static final String GROUP_ID =
            "shop-business-operation-group";

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    private final Environment environment;

    public BusinessOperationKafkaConfig(Environment environment) {
        this.environment = environment;
    }

    @Bean
    public ConsumerFactory<String, Object>
    businessOperationConsumerFactory() {

        JsonDeserializer<Object> deserializer =
                new JsonDeserializer<>(Object.class);

        deserializer.addTrustedPackages(
                "com.locato.constants.events.businessoperation"
        );

        Map<String, Object> props = new HashMap<>();

        props.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        props.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                GROUP_ID
        );

        props.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        props.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                JsonDeserializer.class
        );

        String protocol = environment.getProperty("spring.kafka.properties.security.protocol");
        String mechanism = environment.getProperty("spring.kafka.properties.sasl.mechanism");
        String jaasConfig = environment.getProperty("spring.kafka.properties.sasl.jaas.config");

        String truststoreLocation = environment.getProperty("spring.kafka.properties.ssl.truststore.location");
        String truststorePassword = environment.getProperty("spring.kafka.properties.ssl.truststore.password");
        String truststoreType = environment.getProperty("spring.kafka.properties.ssl.truststore.type");
        String keystoreLocation = environment.getProperty("spring.kafka.properties.ssl.keystore.location");
        String keystorePassword = environment.getProperty("spring.kafka.properties.ssl.keystore.password");
        String keystoreType = environment.getProperty("spring.kafka.properties.ssl.keystore.type");

        if (protocol != null && !protocol.isBlank()) {
            props.put("security.protocol", protocol);
        }

        if (mechanism != null && !mechanism.isBlank()) {
            props.put("sasl.mechanism", mechanism);
        }

        if (jaasConfig != null && !jaasConfig.isBlank()) {
            props.put("sasl.jaas.config", jaasConfig);
        }

        if (truststoreLocation != null && !truststoreLocation.isBlank()) {
            props.put("ssl.truststore.location", truststoreLocation);
        }

        if (truststorePassword != null && !truststorePassword.isBlank()) {
            props.put("ssl.truststore.password", truststorePassword);
        }

        if (truststoreType != null && !truststoreType.isBlank()) {
            props.put("ssl.truststore.type", truststoreType);
        }

        if (keystoreLocation != null && !keystoreLocation.isBlank()) {
            props.put("ssl.keystore.location", keystoreLocation);
        }

        if (keystorePassword != null && !keystorePassword.isBlank()) {
            props.put("ssl.keystore.password", keystorePassword);
        }

        if (keystoreType != null && !keystoreType.isBlank()) {
            props.put("ssl.keystore.type", keystoreType);
        }

        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                deserializer
        );
    }

    @Bean(name = "businessOperationKafkaListenerContainerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, Object>
    businessOperationKafkaListenerContainerFactory() {

        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                businessOperationConsumerFactory()
        );

        return factory;
    }
}
