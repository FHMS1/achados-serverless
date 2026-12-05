package br.com.achados;

import java.util.ArrayList;
import java.util.List;

/** Repositório de teste: guarda os achados numa lista. */
class AchadoRepositorioEmMemoria implements AchadoRepositorio {

    private final List<Achado> achados = new ArrayList<>();

    @Override
    public void salvar(Achado achado) {
        achados.add(achado);
    }

    @Override
    public boolean substituir(Achado achado) {
        for (int i = 0; i < achados.size(); i++) {
            if (achados.get(i).id().equals(achado.id())) {
                achados.set(i, achado);
                return true;
            }
        }
        return false;
    }

    @Override
    public void apagar(String id) {
        achados.removeIf(achado -> achado.id().equals(id));
    }

    @Override
    public List<Achado> listar() {
        return List.copyOf(achados);
    }
}
