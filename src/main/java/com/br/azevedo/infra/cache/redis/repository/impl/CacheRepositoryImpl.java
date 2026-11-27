package com.br.azevedo.infra.cache.redis.repository.impl;

import com.br.azevedo.infra.cache.redis.repository.ICacheRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;

import static com.br.azevedo.utils.JsonUtils.objectMapper;

@Slf4j
@Repository
@RequiredArgsConstructor
public class CacheRepositoryImpl implements ICacheRepository {
    public static final String NAO_FOI_LOCALIZADO_NENHUM_CACHE_COM_A_CHAVE = "Não foi localizado nenhum cache com a chave {}";
    private final CacheManager cacheManager;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void removeCacheByNameAndKey(String cacheName, Object key) {
        String fullKey = cacheName + "::" + key.toString();
        try {
            if (redisTemplate != null) {
                redisTemplate.delete(fullKey);
            }
        } catch (Exception e) {
            log.debug("Erro ao remover chave [{}] via RedisTemplate: {}", fullKey, e.getMessage());
        }
        Cache cache = cacheManager != null ? cacheManager.getCache(cacheName) : null;
        if (cache != null) {
            cache.evictIfPresent(key);
        }
    }

    @Override
    public <T> T getCacheByNameAndKey(String cacheName, Object key, Class<T> returnType) {
        String fullKey = cacheName + "::" + key.toString();
        try {
            if (redisTemplate != null) {
                Object directValue = redisTemplate.opsForValue().get(fullKey);
                if (directValue != null) {
                    if (returnType.isInstance(directValue)) {
                        return returnType.cast(directValue);
                    }
                    if (returnType == String.class) {
                        return returnType.cast(directValue.toString());
                    }
                    return objectMapper().convertValue(directValue, returnType);
                }
            }
        } catch (Exception e) {
            log.debug("Erro ao buscar chave [{}] via RedisTemplate: {}", fullKey, e.getMessage());
        }
        Cache cache = cacheManager != null ? cacheManager.getCache(cacheName) : null;
        return (T)(cache != null ? cache.get(key, returnType) : null);
    }

    @Override
    public <T> T getCacheByNameAndKey(String cacheName, Object key, TypeReference<T> returnType) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            Object value = cache.get(key, Object.class); // Recupera o valor bruto do cache
            if (value != null) {
                try {
                    // Converte o valor bruto para JSON e desserializa para o tipo esperado
                    return objectMapper().readValue(value.toString(), returnType);
                } catch (Exception e) {
                    throw new RuntimeException("Erro ao desserializar objeto do cache", e);
                }
            }
        }
        return null;
    }

    @Override
    public void saveCacheByNameAndKey(String cacheName, Object key, Object value) {
        saveCacheByNameAndKey(cacheName, key, value, null);
    }

    @Override
    public void saveCacheByNameAndKey(String cacheName, Object key, Object value, Duration ttl) {
        String fullKey = cacheName + "::" + key.toString();
        if (ttl != null && ttl.toMillis() > 0) {
            if (redisTemplate == null) {
                log.warn("RedisTemplate não configurado para salvar cache [{}]", cacheName);
                return;
            }
            try {
                redisTemplate.opsForValue().set(fullKey, value, ttl);
            } catch (Exception e) {
                log.debug("Erro ao salvar chave [{}] via RedisTemplate: {}", fullKey, e.getMessage());
            }
            return;
        }

        Cache cache = cacheManager != null ? cacheManager.getCache(cacheName) : null;
        if (cache == null) {
            log.warn("Cache {} não encontrado", cacheName);
            return;
        }
        cache.put(key, value);
    }

    @Override
    public void clearCacheByName(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}
