package br.com.achados;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.JsonNode;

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
        Achado achado = new Achado(UUID.randomUUID().toString(), oQue, onde);
        repositorio.salvar(achado);
        return RespostasHttp.json(201, achado);
    }
}
