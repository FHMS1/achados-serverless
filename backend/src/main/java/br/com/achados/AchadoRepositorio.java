package br.com.achados;

import java.util.List;

/** Porta de acesso aos achados, independente do armazenamento. */
public interface AchadoRepositorio {

    void salvar(Achado achado);

    List<Achado> listar();

    /** Apaga o achado pelo id. Se ele não existir, não faz nada. */
    void apagar(String id);
}
