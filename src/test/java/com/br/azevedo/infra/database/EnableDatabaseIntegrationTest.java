package com.br.azevedo.infra.database;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class EnableDatabaseIntegrationTest {

    @Configuration
    @EnableDatabase
    static class TestAppConfig {
    }

    @Configuration
    static class CustomDataSourceConfig {
        @Bean
        public DataSource customDataSource() {
            return (DataSource) java.lang.reflect.Proxy.newProxyInstance(
                    DataSource.class.getClassLoader(),
                    new Class<?>[]{DataSource.class},
                    (proxy, method, args) -> null
            );
        }
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestAppConfig.class);

    @Test
    @DisplayName("Não deve registrar DataSource quando database.enabled não for configurado (default desativado)")
    void shouldNotRegisterDataSourceWhenDatabaseNotEnabled() {
        contextRunner
                .withPropertyValues(
                        "database.url=jdbc:postgresql://localhost:5432/test_db",
                        "database.user=test_user",
                        "database.pass=test_pass"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(DataSource.class);
                    assertThat(context).doesNotHaveBean(HikariDataSource.class);
                });
    }

    @Test
    @DisplayName("Não deve registrar DataSource quando database.enabled=false")
    void shouldNotRegisterDataSourceWhenDatabaseExplicitlyDisabled() {
        contextRunner
                .withPropertyValues(
                        "database.enabled=false",
                        "database.url=jdbc:postgresql://localhost:5432/test_db",
                        "database.user=test_user",
                        "database.pass=test_pass"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(DataSource.class);
                    assertThat(context).doesNotHaveBean(HikariDataSource.class);
                });
    }

    @Test
    @DisplayName("Deve registrar HikariDataSource com valores default do PRD quando database.enabled=true")
    void shouldRegisterHikariDataSourceWithDefaultsWhenEnabled() {
        contextRunner
                .withPropertyValues(
                        "spring.application.name=fatura-services",
                        "database.enabled=true",
                        "database.url=jdbc:h2:mem:fatura_db;DB_CLOSE_DELAY=-1",
                        "database.user=automacao",
                        "database.pass=fatura_automacao",
                        "database.default-schema=PUBLIC"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(DataSource.class);
                    assertThat(context).hasSingleBean(HikariDataSource.class);

                    HikariDataSource ds = context.getBean(HikariDataSource.class);
                    assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:h2:mem:fatura_db;DB_CLOSE_DELAY=-1");
                    assertThat(ds.getUsername()).isEqualTo("automacao");
                    assertThat(ds.getPassword()).isEqualTo("fatura_automacao");
                    assertThat(ds.getSchema()).isEqualTo("PUBLIC");

                    // Defaults recomendados no PRD
                    assertThat(ds.getMaximumPoolSize()).isEqualTo(10);
                    assertThat(ds.getMinimumIdle()).isEqualTo(2);
                    assertThat(ds.getIdleTimeout()).isEqualTo(300_000L);
                    assertThat(ds.getMaxLifetime()).isEqualTo(1_200_000L);
                    assertThat(ds.getConnectionTimeout()).isEqualTo(10_000L);
                    assertThat(ds.getPoolName()).isEqualTo("fatura-services-hikari-pool");
                    assertThat(ds.isAutoCommit()).isTrue();
                });
    }

    @Test
    @DisplayName("Deve aplicar propriedades customizadas do pool quando informadas em database.pool.*")
    void shouldApplyCustomPoolPropertiesWhenConfigured() {
        contextRunner
                .withPropertyValues(
                        "database.enabled=true",
                        "database.url=jdbc:h2:mem:custom_db;DB_CLOSE_DELAY=-1",
                        "database.user=usr",
                        "database.pass=pwd",
                        "database.pool.maximum-pool-size=25",
                        "database.pool.minimum-idle=5",
                        "database.pool.idle-timeout=120000",
                        "database.pool.max-lifetime=900000",
                        "database.pool.connection-timeout=15000",
                        "database.pool.pool-name=meu-custom-pool",
                        "database.pool.auto-commit=false"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    HikariDataSource ds = context.getBean(HikariDataSource.class);
                    assertThat(ds.getMaximumPoolSize()).isEqualTo(25);
                    assertThat(ds.getMinimumIdle()).isEqualTo(5);
                    assertThat(ds.getIdleTimeout()).isEqualTo(120_000L);
                    assertThat(ds.getMaxLifetime()).isEqualTo(900_000L);
                    assertThat(ds.getConnectionTimeout()).isEqualTo(15_000L);
                    assertThat(ds.getPoolName()).isEqualTo("meu-custom-pool");
                    assertThat(ds.isAutoCommit()).isFalse();
                });
    }

    @Test
    @DisplayName("Deve aceitar aliases de configuração (username, password, schema)")
    void shouldRespectAliasesForUsernamePasswordAndSchema() {
        contextRunner
                .withPropertyValues(
                        "database.enabled=true",
                        "database.url=jdbc:h2:mem:alias_db;DB_CLOSE_DELAY=-1",
                        "database.username=alias_user",
                        "database.password=alias_pass",
                        "database.schema=PUBLIC"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    HikariDataSource ds = context.getBean(HikariDataSource.class);
                    assertThat(ds.getUsername()).isEqualTo("alias_user");
                    assertThat(ds.getPassword()).isEqualTo("alias_pass");
                    assertThat(ds.getSchema()).isEqualTo("PUBLIC");
                    assertThat(ds.getPoolName()).isEqualTo("commons-hikari-pool");
                });
    }

    @Test
    @DisplayName("Deve respeitar DataSource já existente no contexto (@ConditionalOnMissingBean)")
    void shouldRespectExistingDataSourceBeanWhenPresent() {
        new ApplicationContextRunner()
                .withUserConfiguration(CustomDataSourceConfig.class, TestAppConfig.class)
                .withPropertyValues(
                        "database.enabled=true",
                        "database.url=jdbc:h2:mem:custom_db;DB_CLOSE_DELAY=-1",
                        "database.user=usr",
                        "database.pass=pwd"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(DataSource.class);
                    assertThat(context).doesNotHaveBean(HikariDataSource.class);
                });
    }

    @Test
    @DisplayName("Deve falhar inicialização se database.enabled=true mas database.url estiver ausente")
    void shouldFailStartupWhenUrlMissingAndEnabledIsTrue() {
        contextRunner
                .withPropertyValues(
                        "database.enabled=true",
                        "database.user=usr",
                        "database.pass=pwd"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalArgumentException.class)
                            .hasRootCauseMessage("A propriedade 'database.url' é obrigatória quando 'database.enabled=true'.");
                });
    }
}
