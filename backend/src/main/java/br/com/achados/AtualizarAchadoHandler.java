package br.com.achados;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

/** Responde PUT /achados/{id}: troca "o que" e "onde" de um achado que já existe. */
public class AtualizarAchadoHandler
        implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final AchadoRepositorio repositorio;

    public AtualizarAchadoHandler() {
        this(new AchadoRepositorioDynamo());
    }

    public AtualizarAchadoHandler(AchadoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent evento, Context contexto) {
        Map<String, String> parametros = evento.getPathParameters();
        String id = parametros == null ? null : parametros.get("id");
        if (id == null || id.isBlank()) {
            return RespostasHttp.erro(400, "O id do achado é obrigatório");
        }
        JsonNode json = CorpoJson.lerObjeto(evento);
        if (json == null) {
            return RespostasHttp.erro(400, "O corpo da requisição deve ser um JSON válido");
        }
        String oQue = CorpoJson.textoOuNulo(json, "oQue");
        String onde = CorpoJson.textoOuNulo(json, "onde");
        if (oQue == null) {
            return RespostasHttp.erro(400, "O campo oQue é obrigatório");
        }
        if (onde == null) {
            return RespostasHttp.erro(400, "O campo onde é obrigatório");
        }
        Achado achado = new Achado(id, oQue, onde);
        if (!repositorio.substituir(achado)) {
            return RespostasHttp.erro(404, "Achado não encontrado");
        }
        return RespostasHttp.json(200, achado);
    }
}
