package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListarAchadosHandlerTest {

    @Test
    void retorna200ComListaVazia() {
        APIGatewayV2HTTPResponse resposta =
                new ListarAchadosHandler().handleRequest(APIGatewayV2HTTPEvent.builder().build(), null);

        assertEquals(200, resposta.getStatusCode());
        assertEquals("[]", resposta.getBody());
    }
}
