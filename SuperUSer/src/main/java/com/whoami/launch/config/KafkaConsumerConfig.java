package com.whoami.launch.config;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
@Configuration
public class KafkaConsumerConfig {
    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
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
    public ConsumerFactory<String, Object> consumerFactory() {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ConsumerConfig.GROUP_ID_CONFIG, "superuser-group");
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        config.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        config.put(JsonDeserializer.TRUSTED_PACKAGES, "*");

        if (securityProtocol != null && !securityProtocol.isBlank()) {
            config.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, securityProtocol);
        }
        if (saslMechanism != null && !saslMechanism.isBlank()) {
            config.put(SaslConfigs.SASL_MECHANISM, saslMechanism);
        }
        if (saslJaasConfig != null && !saslJaasConfig.isBlank()) {
            config.put(SaslConfigs.SASL_JAAS_CONFIG, saslJaasConfig);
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

        return new DefaultKafkaConsumerFactory<>(
                config,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(new JsonDeserializer<>(Object.class, false))
        );
    }
    private boolean hasSaslConfiguration() {
        return securityProtocol != null && !securityProtocol.isBlank()
                && saslMechanism != null && !saslMechanism.isBlank()
                && saslJaasConfig != null && !saslJaasConfig.isBlank();
    }
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());
        return factory;
    }
}
