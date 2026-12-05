package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegistrarAchadoHandlerTest {

    private final AchadoRepositorioEmMemoria repo = new AchadoRepositorioEmMemoria();
    private final RegistrarAchadoHandler handler = new RegistrarAchadoHandler(repo);

    private APIGatewayV2HTTPResponse chamar(String corpo) {
        return handler.handleRequest(APIGatewayV2HTTPEvent.builder().withBody(corpo).build(), null);
    }

    @Test
    void registroValidoDevolve201ComIdEGravaNoRepositorio() throws Exception {
        var resposta = chamar("{\"oQue\":\"Guarda-chuva azul\",\"onde\":\"Praça central\"}");

        assertEquals(201, resposta.getStatusCode());
        JsonNode json = RespostasHttp.MAPPER.readTree(resposta.getBody());
        assertEquals("Guarda-chuva azul", json.get("oQue").asText());
        assertEquals("Praça central", json.get("onde").asText());
        assertDoesNotThrow(() -> java.util.UUID.fromString(json.get("id").asText()));
        assertEquals(1, repo.listar().size());
    }

    @Test
    void semOQueDevolve400() throws Exception {
        var resposta = chamar("{\"onde\":\"Praça central\"}");

        assertEquals(400, resposta.getStatusCode());
        assertTrue(RespostasHttp.MAPPER.readTree(resposta.getBody()).has("erro"));
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void semOndeDevolve400() {
        assertEquals(400, chamar("{\"oQue\":\"Guarda-chuva azul\"}").getStatusCode());
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void corpoQueNaoEJsonDevolve400() throws Exception {
        var resposta = chamar("isto não é json");

        assertEquals(400, resposta.getStatusCode());
        assertTrue(RespostasHttp.MAPPER.readTree(resposta.getBody()).has("erro"));
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void corpoAusenteDevolve400() {
        assertEquals(400, chamar(null).getStatusCode());
    }
}
