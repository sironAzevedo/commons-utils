# @EnableDatabase — Configuração Centralizada de Banco de Dados com HikariCP

O módulo `@EnableDatabase` do `commons-utils` fornece uma infraestrutura padronizada e otimizada de conexão com banco de dados relacional utilizando o **HikariCP** como pool de conexões.

Esta solução foi projetada com base nas recomendações de arquitetura da **Solução 1.2 do PRD**, eliminando os riscos de alto consumo de memória, vazamento de sockets e churn de conexões JDBC ocasionados pelo uso de drivers sem pooling (como `DriverManagerDataSource`).

---

## 1. Características e Benefícios

* **Pool de Conexões de Alta Performance:** Utiliza `HikariDataSource`, mantendo conexões ativas reutilizáveis e evitando novas conexões TCP por requisição/query.
* **Opt-in Explícito (Segurança):** A infraestrutura fica **100% desativada por padrão** e só é ativada se `database.enabled=true` for configurado no `application.yml`.
* **Defaults Prontos para Produção:** Caso a aplicação cliente não defina parâmetros de tuning do pool, são aplicados automaticamente os valores recomendados para ambientes em containers (1.0 vCPU / 800MB–1GB RAM).
* **Compatibilidade e Aliases:** Suporta tanto `database.user` quanto `database.username`, `database.pass` quanto `database.password`, e `database.default-schema` quanto `database.schema`.
* **Não Invasivo (`@ConditionalOnMissingBean`):** Se a aplicação cliente já possuir ou declarar um bean customizado de `DataSource`, o `commons-utils` não sobrescreve nem interfere no contexto.

---

## 2. Como Utilizar na Aplicação Cliente

### Passo 1: Dependência no `pom.xml` da Aplicação Cliente
Certifique-se de que a aplicação cliente inclui o `commons-utils` e o driver JDBC do seu banco (ex.: PostgreSQL):

```xml
<dependency>
    <groupId>com.br.azevedo</groupId>
    <artifactId>commons-utils</artifactId>
    <version>${commons-utils.version}</version>
</dependency>

<!-- Driver JDBC da sua base (ex: PostgreSQL) -->
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```

### Passo 2: Habilitar a Anotação na Classe Principal
Adicione `@EnableDatabase` na classe anotada com `@SpringBootApplication` (ou em uma classe `@Configuration`):

```java
package br.com.fatura;

import com.br.azevedo.infra.database.EnableDatabase;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDatabase
@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

> **Atenção:** Caso a aplicação exclua `DataSourceAutoConfiguration.class` em `@SpringBootApplication(exclude = {...})`, certifique-se de remover essa exclusão ou remover configurações legadas que instanciem `DriverManagerDataSource`.

---

## 3. Exemplos de Configuração no `application.yml`

### Cenário A — Uso Básico (com defaults do pool HikariCP)
Basta informar `database.enabled: true` e os dados de conexão. O pool HikariCP adotará automaticamente os valores recomendados:

```yaml
database:
  enabled: true
  url: ${DATABASE_URL:jdbc:postgresql://localhost:5433/fatura_db}
  driver-class-name: org.postgresql.Driver
  user: ${DATABASE_USER:automacao}
  pass: ${DATABASE_PASS:fatura_automacao}
  default-schema: ${DATABASE_SCHEMA:public}
```

### Cenário B — Personalização Avançada do Pool HikariCP
Caso o serviço necessite de limites específicos de conexões ou timeouts diferenciados:

```yaml
database:
  enabled: true
  url: ${DATABASE_URL}
  driver-class-name: org.postgresql.Driver
  user: ${DATABASE_USER}
  pass: ${DATABASE_PASS}
  default-schema: ${DATABASE_SCHEMA:public}
  pool:
    maximum-pool-size: 15             # Máximo de conexões simultâneas
    minimum-idle: 3                  # Mínimo de conexões ociosas mantidas
    idle-timeout: 180000             # 3 min (em ms)
    max-lifetime: 900000             # 15 min (em ms)
    connection-timeout: 15000        # 15s (em ms)
    pool-name: fatura-custom-pool    # Nome do pool para logs e métricas
    auto-commit: true
    leak-detection-threshold: 20000  # Loga WARN se conexão ficar aberta > 20s
    data-source-properties:
      reWriteBatchedInserts: "true"
      stringtype: "unspecified"
```

### Cenário C — Desativando em Profiles de Teste
Para desativar em profiles específicos (ex.: `application-test.yml`), defina:

```yaml
database:
  enabled: false
```

---

## 4. Tabela Completa de Propriedades e Defaults

### Conexão Básica

| Propriedade | Padrão | Descrição |
|---|---|---|
| `database.enabled` | `false` | Ativa a criação do DataSource gerenciado pelo pool HikariCP |
| `database.url` | *(obrigatório)* | URL de conexão JDBC |
| `database.driver-class-name` | *(opcional)* | Nome da classe do Driver JDBC (Hikari infere automaticamente) |
| `database.user` / `database.username` | `null` | Usuário do banco de dados |
| `database.pass` / `database.password` | `null` | Senha do banco de dados |
| `database.default-schema` / `database.schema` | `null` | Schema padrão da conexão |

### Tuning do Pool HikariCP (`database.pool.*`)

| Propriedade | Padrão | Descrição / Recomendação |
|---|---|---|
| `database.pool.maximum-pool-size` | `10` | Adequado para containers de 1.0 vCPU e 800MB–1GB de RAM |
| `database.pool.minimum-idle` | `2` | Conexões mantidas prontas para requisições imediatas |
| `database.pool.idle-timeout` | `300000` (5 min) | Tempo máximo de ociosidade antes de fechar conexões além de minimum-idle |
| `database.pool.max-lifetime` | `1200000` (20 min) | Recicla conexões antes de timeouts de infraestrutura/firewalls |
| `database.pool.connection-timeout` | `10000` (10s) | Tempo máximo que uma thread aguarda por conexão antes de estourar timeout |
| `database.pool.pool-name` | `${spring.application.name}-hikari-pool` | Nome identificador do pool nos logs e no Actuator/APM |
| `database.pool.auto-commit` | `true` | Comportamento padrão de transação do driver JDBC |
| `database.pool.keepalive-time` | `0` (desativado) | Frequência de ping para manter conexões ativas através de firewalls |
| `database.pool.leak-detection-threshold` | `0` (desativado) | Tempo limite (ms) para acusar suspeita de vazamento de conexão |
| `database.pool.connection-test-query` | `null` | Query de teste (JDBC4 usa `Connection.isValid()` por padrão) |
| `database.pool.data-source-properties` | `{}` | Mapa chave-valor de propriedades repassadas ao driver JDBC |
