package br.com.achados;

import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Guarda os achados numa tabela do DynamoDB. O nome vem de TABELA_ACHADOS. */
public class AchadoRepositorioDynamo implements AchadoRepositorio {

    private final DynamoDbClient cliente;
    private final String tabela;

    public AchadoRepositorioDynamo() {
        this(DynamoDbClient.builder().httpClient(UrlConnectionHttpClient.create()).build(),
                System.getenv("TABELA_ACHADOS"));
    }

    AchadoRepositorioDynamo(DynamoDbClient cliente, String tabela) {
        if (tabela == null || tabela.isBlank()) {
            throw new IllegalStateException("Variável de ambiente TABELA_ACHADOS não definida");
        }
        this.cliente = cliente;
        this.tabela = tabela;
    }

    @Override
    public void salvar(Achado achado) {
        cliente.putItem(PutItemRequest.builder()
                .tableName(tabela)
                .item(item(achado))
                .build());
    }

    @Override
    public boolean substituir(Achado achado) {
        try {
            cliente.putItem(PutItemRequest.builder()
                    .tableName(tabela)
                    .item(item(achado))
                    .conditionExpression("attribute_exists(id)")
                    .build());
            return true;
        } catch (ConditionalCheckFailedException e) {
            return false;
        }
    }

    @Override
    public List<Achado> listar() {
        List<Achado> achados = new ArrayList<>();
        cliente.scanPaginator(ScanRequest.builder().tableName(tabela).build())
                .items()
                .forEach(item -> achados.add(new Achado(
                        item.get("id").s(), item.get("oQue").s(), item.get("onde").s())));
        return achados;
    }

    @Override
    public void apagar(String id) {
        cliente.deleteItem(DeleteItemRequest.builder()
                .tableName(tabela)
                .key(Map.of("id", texto(id)))
                .build());
    }

    private static Map<String, AttributeValue> item(Achado achado) {
        return Map.of(
                "id", texto(achado.id()),
                "oQue", texto(achado.oQue()),
                "onde", texto(achado.onde()));
    }

    private static AttributeValue texto(String valor) {
        return AttributeValue.builder().s(valor).build();
    }
}
