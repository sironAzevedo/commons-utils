package com.br.azevedo.infra.cache.redis;

import com.br.azevedo.infra.cache.CacheProperties;
import io.lettuce.core.resource.ClientResources;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class RedisCacheFactoryTest {

    private final RedisCacheFactory factory = new RedisCacheFactory();

    @Test
    @DisplayName("Deve criar LettuceConnectionFactory com ClientResources limitado e timeout de 5 segundos")
    void shouldCreateLettuceConnectionFactoryWithTunedResourcesAndTimeout() {
        CacheProperties cacheProperties = new CacheProperties();
        RedisProperties redisConfig = new RedisProperties("localhost", 6379, 0, "secret");
        cacheProperties.getRedis().setConfig(redisConfig);

        LettuceConnectionFactory connectionFactory = factory.redisConnectionFactory(cacheProperties);

        assertThat(connectionFactory).isNotNull();

        LettuceClientConfiguration clientConfig = connectionFactory.getClientConfiguration();
        assertThat(clientConfig.getCommandTimeout()).isEqualTo(Duration.ofSeconds(5));

        ClientResources resources = clientConfig.getClientResources().orElse(null);
        assertThat(resources).isNotNull();
        assertThat(resources.ioThreadPoolSize()).isEqualTo(2);
        assertThat(resources.computationThreadPoolSize()).isEqualTo(2);
    }
}
