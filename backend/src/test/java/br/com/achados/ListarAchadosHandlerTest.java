package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListarAchadosHandlerTest {

    @Test
    void listaVemEmOrdemDeOQue() throws Exception {
        var repo = new AchadoRepositorioEmMemoria();
        repo.salvar(new Achado("1", "Guarda-chuva azul", "Praça central"));
        repo.salvar(new Achado("2", "Chave com chaveiro", "Padaria"));
        repo.salvar(new Achado("3", "carteira preta", "Ponto de ônibus"));

        var resposta = new ListarAchadosHandler(repo)
                .handleRequest(APIGatewayV2HTTPEvent.builder().build(), null);

        assertEquals(200, resposta.getStatusCode());
        JsonNode lista = RespostasHttp.MAPPER.readTree(resposta.getBody());
        assertEquals(3, lista.size());
        assertEquals("carteira preta", lista.get(0).get("oQue").asText());
        assertEquals("Chave com chaveiro", lista.get(1).get("oQue").asText());
        assertEquals("Guarda-chuva azul", lista.get(2).get("oQue").asText());
        assertEquals("Ponto de ônibus", lista.get(0).get("onde").asText());
    }

    @Test
    void semAchadosDevolveListaVazia() {
        var resposta = new ListarAchadosHandler(new AchadoRepositorioEmMemoria())
                .handleRequest(APIGatewayV2HTTPEvent.builder().build(), null);

        assertEquals(200, resposta.getStatusCode());
        assertEquals("[]", resposta.getBody());
    }
}
