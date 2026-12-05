package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

/** Monta respostas JSON para o API Gateway. */
final class RespostasHttp {

    static final ObjectMapper MAPPER = new ObjectMapper();

    private RespostasHttp() {}

    static APIGatewayV2HTTPResponse json(int status, Object corpo) {
        try {
            return APIGatewayV2HTTPResponse.builder()
                    .withStatusCode(status)
                    .withHeaders(Map.of("Content-Type", "application/json; charset=utf-8"))
                    .withBody(MAPPER.writeValueAsString(corpo))
                    .build();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao montar a resposta JSON", e);
        }
    }

    static APIGatewayV2HTTPResponse semConteudo() {
        return APIGatewayV2HTTPResponse.builder().withStatusCode(204).build();
    }

    static APIGatewayV2HTTPResponse erro(int status, String mensagem) {
        return json(status, Map.of("erro", mensagem));
    }
}
