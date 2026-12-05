package br.com.achados;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;

import java.util.Map;

/** Responde DELETE /achados/{id}: o dono apareceu, o achado sai da lista. */
public class DevolverAchadoHandler
        implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final AchadoRepositorio repositorio;

    public DevolverAchadoHandler() {
        this(new AchadoRepositorioDynamo());
    }

    public DevolverAchadoHandler(AchadoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent evento, Context contexto) {
        Map<String, String> parametros = evento.getPathParameters();
        String id = parametros == null ? null : parametros.get("id");
        if (id == null || id.isBlank()) {
            return RespostasHttp.erro(400, "O id do achado é obrigatório");
        }
        repositorio.apagar(id);
        return RespostasHttp.semConteudo();
    }
}
