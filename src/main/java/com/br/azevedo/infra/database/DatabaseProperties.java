package com.br.azevedo.infra.database;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * Propriedades de configuração para centralização de conexão com banco de dados e pool HikariCP.
 * Mapeia propriedades sob o prefixo 'database'.
 */
@Data
@ConfigurationProperties(prefix = "database")
public class DatabaseProperties {

    /**
     * Habilita a configuração centralizada do DataSource HikariCP.
     * Default: false (sempre desativada a menos que explicitamente habilitada).
     */
    private Boolean enabled = false;

    /**
     * URL de conexão JDBC. Exemplo: jdbc:postgresql://localhost:5432/fatura_db
     */
    private String url;

    /**
     * Classe do driver JDBC (opcional; inferida automaticamente pelo HikariCP com base na URL se omitida).
     */
    private String driverClassName;

    /**
     * Usuário do banco de dados (propriedade 'user').
     */
    private String user;

    /**
     * Alias para o usuário do banco de dados (propriedade 'username').
     */
    private String username;

    /**
     * Senha do banco de dados (propriedade 'pass').
     */
    private String pass;

    /**
     * Alias para a senha do banco de dados (propriedade 'password').
     */
    private String password;

    /**
     * Schema padrão (propriedade 'default-schema' ou 'default_schema').
     */
    private String defaultSchema;

    /**
     * Alias para o schema padrão (propriedade 'schema').
     */
    private String schema;

    /**
     * Configurações específicas do pool de conexões HikariCP.
     */
    private PoolConfig pool = new PoolConfig();

    /**
     * Retorna o usuário resolvido considerando 'user' ou 'username'.
     */
    public String getResolvedUsername() {
        if (StringUtils.isNotBlank(user)) {
            return user.trim();
        }
        if (StringUtils.isNotBlank(username)) {
            return username.trim();
        }
        return null;
    }

    /**
     * Retorna a senha resolvida considerando 'pass' ou 'password'.
     */
    public String getResolvedPassword() {
        if (StringUtils.isNotBlank(pass)) {
            return pass;
        }
        if (StringUtils.isNotBlank(password)) {
            return password;
        }
        return null;
    }

    /**
     * Retorna o schema resolvido considerando 'default-schema' ou 'schema'.
     */
    public String getResolvedSchema() {
        if (StringUtils.isNotBlank(defaultSchema)) {
            return defaultSchema.trim();
        }
        if (StringUtils.isNotBlank(schema)) {
            return schema.trim();
        }
        return null;
    }

    /**
     * Configurações de ajuste do pool de conexões (HikariCP).
     */
    @Data
    public static class PoolConfig {

        /**
         * Tamanho máximo do pool de conexões. Default: 10 (conforme Solução 1.2 do PRD).
         */
        private Integer maximumPoolSize = 10;

        /**
         * Mínimo de conexões ociosas mantidas no pool. Default: 2.
         */
        private Integer minimumIdle = 2;

        /**
         * Tempo máximo de ociosidade de uma conexão antes de ser liberada (em milissegundos). Default: 300000 (5 min).
         */
        private Long idleTimeout = 300_000L;

        /**
         * Tempo máximo de vida útil de uma conexão no pool (em milissegundos). Default: 1200000 (20 min).
         */
        private Long maxLifetime = 1_200_000L;

        /**
         * Tempo limite para aguardar uma conexão do pool (em milissegundos). Default: 10000 (10s).
         */
        private Long connectionTimeout = 10_000L;

        /**
         * Nome identificador do pool para logs e métricas. Default: 'commons-hikari-pool' (ou '${spring.application.name}-hikari-pool').
         */
        private String poolName = "commons-hikari-pool";

        /**
         * Se o auto-commit deve ser habilitado nas conexões. Default: true.
         */
        private Boolean autoCommit = true;

        /**
         * Frequência para validação de conexões ativas (em milissegundos). Default: 0 (desabilitado).
         */
        private Long keepaliveTime = 0L;

        /**
         * Limite para detecção de vazamento de conexão (em milissegundos). Default: 0 (desabilitado).
         */
        private Long leakDetectionThreshold = 0L;

        /**
         * Query SQL para testar a validade da conexão (opcional; se omitida, o driver JDBC4 usa Connection.isValid()).
         */
        private String connectionTestQuery;

        /**
         * Propriedades extras repassadas diretamente ao driver JDBC subjacente.
         */
        private Map<String, String> dataSourceProperties = new HashMap<>();
    }
}
