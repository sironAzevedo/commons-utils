package com.br.azevedo.infra.cache.redis.repository.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CacheRepositoryImplTest {

    @Mock
    private CacheManager cacheManager;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private Cache cache;

    private CacheRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new CacheRepositoryImpl(cacheManager, redisTemplate);
    }

    @Test
    @DisplayName("Deve salvar direto no RedisTemplate quando TTL explicito for informado, mesmo sem cache no CacheManager")
    void saveCacheByNameAndKey_comTtlExplicito_salvaSemConsultarCacheManager() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        Duration ttl = Duration.ofHours(24);

        repository.saveCacheByNameAndKey("security_jwt_credentials", "/jwt/secret", "secret-value", ttl);

        verify(valueOperations).set("security_jwt_credentials::/jwt/secret", "secret-value", ttl);
        verifyNoInteractions(cacheManager);
    }

    @Test
    @DisplayName("Deve delegar para cache.put quando TTL nao for informado e o cache estiver declarado")
    void saveCacheByNameAndKey_semTtlECacheDeclarado_delegaParaCachePut() {
        when(cacheManager.getCache("meu_cache")).thenReturn(cache);

        repository.saveCacheByNameAndKey("meu_cache", "chave-1", "valor-1", null);

        verify(cache).put("chave-1", "valor-1");
        verifyNoInteractions(redisTemplate);
    }

    @Test
    @DisplayName("Nao deve gravar no Redis quando TTL nao for informado e o cache nao estiver declarado")
    void saveCacheByNameAndKey_semTtlECacheInexistente_naoGravaNoRedis() {
        when(cacheManager.getCache("cache_inexistente")).thenReturn(null);

        repository.saveCacheByNameAndKey("cache_inexistente", "chave-1", "valor-1", null);

        verify(cacheManager).getCache("cache_inexistente");
        verifyNoInteractions(redisTemplate);
    }
}
