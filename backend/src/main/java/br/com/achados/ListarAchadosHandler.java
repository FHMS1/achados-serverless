package br.com.achados;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;

import java.util.Comparator;
import java.util.List;

/** Responde GET /achados: lista em ordem de "o que". */
public class ListarAchadosHandler
        implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final AchadoRepositorio repositorio;

    public ListarAchadosHandler() {
        this(new AchadoRepositorioDynamo());
    }

    public ListarAchadosHandler(AchadoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent evento, Context contexto) {
        List<Achado> achados = repositorio.listar().stream()
                .sorted(Comparator.comparing(Achado::oQue, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return RespostasHttp.json(200, achados);
    }
}
