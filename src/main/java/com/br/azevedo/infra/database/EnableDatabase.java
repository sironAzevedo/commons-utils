package com.br.azevedo.infra.database;

import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Habilita a configuração centralizada de banco de dados com HikariCP no commons-utils.
 * <p>
 * Por padrão, a configuração permanece desativada a menos que a propriedade
 * {@code database.enabled=true} seja informada explicitamente no application.yml da aplicação cliente.
 * </p>
 *
 * <p>Exemplo de uso na classe principal da aplicação cliente:</p>
 * <pre>{@code
 * @EnableDatabase
 * @SpringBootApplication
 * public class Application { ... }
 * }</pre>
 *
 * <p>Exemplo mínimo no application.yml:</p>
 * <pre>{@code
 * database:
 *   enabled: true
 *   url: jdbc:postgresql://localhost:5432/meu_db
 *   user: postgres
 *   pass: senha
 *   default-schema: public
 * }</pre>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import({
        DatabaseInfraConfig.class
})
public @interface EnableDatabase {
}
