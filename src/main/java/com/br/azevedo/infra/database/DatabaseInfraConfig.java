package com.br.azevedo.infra.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Configuração centralizada de infraestrutura de banco de dados com HikariCP.
 * <p>
 * Ativada apenas se 'database.enabled=true' estiver configurado.
 * Aplica as recomendações de dimensionamento de pool descritas no PRD.
 * </p>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(DatabaseProperties.class)
@ConditionalOnClass(HikariDataSource.class)
@ConditionalOnProperty(prefix = "database", name = "enabled", havingValue = "true", matchIfMissing = false)
public class DatabaseInfraConfig {

    private final DatabaseProperties databaseProperties;

    @Value("${spring.application.name:}")
    private String applicationName;

    @Bean
    @Primary
    @ConditionalOnMissingBean(DataSource.class)
    public DataSource dataSource() {
        log.info("Inicializando DataSource centralizado com pool HikariCP (commons-utils)");

        if (StringUtils.isBlank(databaseProperties.getUrl())) {
            throw new IllegalArgumentException("A propriedade 'database.url' é obrigatória quando 'database.enabled=true'.");
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(databaseProperties.getUrl().trim());

        if (StringUtils.isNotBlank(databaseProperties.getDriverClassName())) {
            config.setDriverClassName(databaseProperties.getDriverClassName().trim());
        }

        String username = databaseProperties.getResolvedUsername();
        if (StringUtils.isNotBlank(username)) {
            config.setUsername(username);
        }

        String password = databaseProperties.getResolvedPassword();
        if (StringUtils.isNotBlank(password)) {
            config.setPassword(password);
        }

        String schema = databaseProperties.getResolvedSchema();
        if (StringUtils.isNotBlank(schema)) {
            config.setSchema(schema);
        }

        DatabaseProperties.PoolConfig pool = databaseProperties.getPool();

        // Nome do pool: se o usuário manteve o padrão 'commons-hikari-pool' e existe spring.application.name, personaliza
        String poolName = pool.getPoolName();
        if ("commons-hikari-pool".equals(poolName) && StringUtils.isNotBlank(applicationName)) {
            poolName = applicationName.trim() + "-hikari-pool";
        }
        config.setPoolName(poolName);

        config.setMaximumPoolSize(pool.getMaximumPoolSize());
        config.setMinimumIdle(pool.getMinimumIdle());
        config.setIdleTimeout(pool.getIdleTimeout());
        config.setMaxLifetime(pool.getMaxLifetime());
        config.setConnectionTimeout(pool.getConnectionTimeout());
        config.setAutoCommit(pool.getAutoCommit());

        if (pool.getKeepaliveTime() != null && pool.getKeepaliveTime() > 0) {
            config.setKeepaliveTime(pool.getKeepaliveTime());
        }

        if (pool.getLeakDetectionThreshold() != null && pool.getLeakDetectionThreshold() > 0) {
            config.setLeakDetectionThreshold(pool.getLeakDetectionThreshold());
        }

        if (StringUtils.isNotBlank(pool.getConnectionTestQuery())) {
            config.setConnectionTestQuery(pool.getConnectionTestQuery().trim());
        }

        if (pool.getDataSourceProperties() != null && !pool.getDataSourceProperties().isEmpty()) {
            pool.getDataSourceProperties().forEach(config::addDataSourceProperty);
        }

        log.info("HikariCP configurado com sucesso - poolName: '{}', maxPoolSize: {}, minIdle: {}, connTimeout: {}ms, schema: '{}'",
                poolName,
                pool.getMaximumPoolSize(),
                pool.getMinimumIdle(),
                pool.getConnectionTimeout(),
                schema != null ? schema : "default");

        return new HikariDataSource(config);
    }
}
