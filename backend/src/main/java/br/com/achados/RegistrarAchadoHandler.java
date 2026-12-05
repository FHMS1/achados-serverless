package br.com.achados;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

/** Responde POST /achados: valida, gera o id e salva. */
public class RegistrarAchadoHandler
        implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final AchadoRepositorio repositorio;

    public RegistrarAchadoHandler() {
        this(new AchadoRepositorioDynamo());
    }

    public RegistrarAchadoHandler(AchadoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent evento, Context contexto) {
        JsonNode json = lerJson(evento);
        if (json == null || !json.isObject()) {
            return RespostasHttp.erro(400, "O corpo da requisição deve ser um JSON válido");
        }
        String oQue = textoOuNulo(json, "oQue");
        String onde = textoOuNulo(json, "onde");
        if (oQue == null) {
            return RespostasHttp.erro(400, "O campo oQue é obrigatório");
        }
        if (onde == null) {
            return RespostasHttp.erro(400, "O campo onde é obrigatório");
        }
        Achado achado = new Achado(UUID.randomUUID().toString(), oQue, onde);
        repositorio.salvar(achado);
        return RespostasHttp.json(201, achado);
    }

    private static JsonNode lerJson(APIGatewayV2HTTPEvent evento) {
        String corpo = evento.getBody();
        if (corpo == null || corpo.isBlank()) {
            return null;
        }
        try {
            if (evento.getIsBase64Encoded()) {
                corpo = new String(Base64.getDecoder().decode(corpo), StandardCharsets.UTF_8);
            }
            return RespostasHttp.MAPPER.readTree(corpo);
        } catch (Exception e) {
            return null;
        }
    }

    private static String textoOuNulo(JsonNode json, String campo) {
        JsonNode no = json.get(campo);
        if (no == null || !no.isTextual() || no.asText().isBlank()) {
            return null;
        }
        return no.asText().trim();
    }
}
