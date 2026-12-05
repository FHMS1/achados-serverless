package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AtualizarAchadoHandlerTest {

    private final AchadoRepositorioEmMemoria repo = new AchadoRepositorioEmMemoria();
    private final AtualizarAchadoHandler handler = new AtualizarAchadoHandler(repo);

    private APIGatewayV2HTTPResponse chamar(Map<String, String> parametros, String corpo) {
        return handler.handleRequest(APIGatewayV2HTTPEvent.builder()
                .withPathParameters(parametros).withBody(corpo).build(), null);
    }

    @Test
    void atualizaSoOItemPedidoMantendoOIdEDevolve200() throws Exception {
        repo.salvar(new Achado("1", "Guarda-chuva azul", "Praça central"));
        repo.salvar(new Achado("2", "Chave", "Padaria"));

        var resposta = chamar(Map.of("id", "1"), "{\"oQue\":\"Guarda-chuva preto\",\"onde\":\"Ponto de ônibus\"}");

        assertEquals(200, resposta.getStatusCode());
        JsonNode json = RespostasHttp.MAPPER.readTree(resposta.getBody());
        assertEquals("1", json.get("id").asText());
        assertEquals("Guarda-chuva preto", json.get("oQue").asText());
        assertEquals("Ponto de ônibus", json.get("onde").asText());
        assertEquals(new Achado("1", "Guarda-chuva preto", "Ponto de ônibus"), repo.listar().get(0));
        assertEquals(new Achado("2", "Chave", "Padaria"), repo.listar().get(1));
    }

    @Test
    void idInexistenteDevolve404SemCriarItem() throws Exception {
        var resposta = chamar(Map.of("id", "nao-existe"), "{\"oQue\":\"Chave\",\"onde\":\"Padaria\"}");

        assertEquals(404, resposta.getStatusCode());
        assertTrue(RespostasHttp.MAPPER.readTree(resposta.getBody()).has("erro"));
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void semOQueDevolve400ENaoAltera() {
        repo.salvar(new Achado("1", "Chave", "Padaria"));

        assertEquals(400, chamar(Map.of("id", "1"), "{\"onde\":\"Praça\"}").getStatusCode());
        assertEquals("Chave", repo.listar().get(0).oQue());
    }

    @Test
    void semOndeDevolve400ENaoAltera() {
        repo.salvar(new Achado("1", "Chave", "Padaria"));

        assertEquals(400, chamar(Map.of("id", "1"), "{\"oQue\":\"Guarda-chuva\"}").getStatusCode());
        assertEquals("Padaria", repo.listar().get(0).onde());
    }

    @Test
    void corpoQueNaoEJsonDevolve400() {
        assertEquals(400, chamar(Map.of("id", "1"), "isto não é json").getStatusCode());
    }

    @Test
    void semIdNoCaminhoDevolve400() {
        assertEquals(400, chamar(null, "{\"oQue\":\"Chave\",\"onde\":\"Padaria\"}").getStatusCode());
        assertEquals(400, chamar(Map.of("id", " "), "{\"oQue\":\"Chave\",\"onde\":\"Padaria\"}").getStatusCode());
    }
}
