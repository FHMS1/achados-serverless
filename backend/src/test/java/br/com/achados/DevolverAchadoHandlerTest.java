package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DevolverAchadoHandlerTest {

    private final AchadoRepositorioEmMemoria repo = new AchadoRepositorioEmMemoria();
    private final DevolverAchadoHandler handler = new DevolverAchadoHandler(repo);

    private APIGatewayV2HTTPResponse chamar(Map<String, String> parametros) {
        return handler.handleRequest(
                APIGatewayV2HTTPEvent.builder().withPathParameters(parametros).build(), null);
    }

    @Test
    void devolverApagaSoOItemPedidoEResponde204() {
        repo.salvar(new Achado("1", "Guarda-chuva azul", "Praça central"));
        repo.salvar(new Achado("2", "Chave", "Padaria"));

        var resposta = chamar(Map.of("id", "1"));

        assertEquals(204, resposta.getStatusCode());
        assertNull(resposta.getBody());
        assertEquals(1, repo.listar().size());
        assertEquals("2", repo.listar().get(0).id());
    }

    @Test
    void idInexistenteResponde204SemMexerNosOutros() {
        repo.salvar(new Achado("1", "Guarda-chuva azul", "Praça central"));

        var resposta = chamar(Map.of("id", "nao-existe"));

        assertEquals(204, resposta.getStatusCode());
        assertEquals(1, repo.listar().size());
    }

    @Test
    void semIdNoCaminhoResponde400() {
        repo.salvar(new Achado("1", "Guarda-chuva azul", "Praça central"));

        assertEquals(400, chamar(null).getStatusCode());
        assertEquals(400, chamar(Map.of("id", "  ")).getStatusCode());
        assertEquals(1, repo.listar().size());
    }
}
