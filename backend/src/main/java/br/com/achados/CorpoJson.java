package br.com.achados;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Lê e valida o corpo JSON das requisições. */
final class CorpoJson {

    private CorpoJson() {}

    /** Devolve o objeto JSON do corpo, ou null se estiver ausente, inválido ou não for um objeto. */
    static JsonNode lerObjeto(APIGatewayV2HTTPEvent evento) {
        String corpo = evento.getBody();
        if (corpo == null || corpo.isBlank()) {
            return null;
        }
        try {
            if (evento.getIsBase64Encoded()) {
                corpo = new String(Base64.getDecoder().decode(corpo), StandardCharsets.UTF_8);
            }
            JsonNode json = RespostasHttp.MAPPER.readTree(corpo);
            return json != null && json.isObject() ? json : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Devolve o texto do campo (sem espaços nas pontas), ou null se faltar ou estiver em branco. */
    static String textoOuNulo(JsonNode json, String campo) {
        JsonNode no = json.get(campo);
        if (no == null || !no.isTextual() || no.asText().isBlank()) {
            return null;
        }
        return no.asText().trim();
    }
}
