package com.br.azevedo.infra.log.xtrid;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.ServletException;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class XTridContextFilterTest {

    private final XTridContextFilter filter = new XTridContextFilter();

    @Test
    @DisplayName("Deve popular MDC durante a execução e remover no finally")
    void shouldPopulateMdcDuringExecutionAndClearInFinally() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(XTridContextFilter.HEADER_TRID, "my-transaction-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        final String[] mdcValuesDuringExecution = new String[2];

        MockFilterChain filterChain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                mdcValuesDuringExecution[0] = MDC.get(XTridContextFilter.HEADER_TRID);
                mdcValuesDuringExecution[1] = MDC.get("transaction.id");
            }
        };

        filter.doFilter(request, response, filterChain);

        assertThat(mdcValuesDuringExecution[0]).isEqualTo("my-transaction-123");
        assertThat(mdcValuesDuringExecution[1]).isEqualTo("[transactionID - my-transaction-123]");
        assertThat(response.getHeader(XTridContextFilter.HEADER_TRID)).isEqualTo("my-transaction-123");

        // Após a execução, o MDC deve estar limpo
        assertThat(MDC.get(XTridContextFilter.HEADER_TRID)).isNull();
        assertThat(MDC.get("transaction.id")).isNull();
    }

    @Test
    @DisplayName("Deve limpar o MDC mesmo quando a cadeia de filtros lançar exceção")
    void shouldClearMdcEvenWhenExceptionOccurs() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        MockFilterChain filterChain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                throw new RuntimeException("Erro inesperado no downstream");
            }
        };

        assertThatThrownBy(() -> filter.doFilter(request, response, filterChain))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Erro inesperado no downstream");

        // O MDC DEVE ser limpo no bloco finally
        assertThat(MDC.get(XTridContextFilter.HEADER_TRID)).isNull();
        assertThat(MDC.get("transaction.id")).isNull();
    }
}
