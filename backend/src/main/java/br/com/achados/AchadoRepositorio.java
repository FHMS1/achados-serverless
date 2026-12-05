package br.com.achados;

import java.util.List;

/** Porta de acesso aos achados, independente do armazenamento. */
public interface AchadoRepositorio {

    void salvar(Achado achado);

    List<Achado> listar();
}
