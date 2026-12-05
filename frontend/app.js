const formulario = document.getElementById("form-achado");
const campoOQue = document.getElementById("oQue");
const campoOnde = document.getElementById("onde");
const botao = document.getElementById("enviar");
const lista = document.getElementById("lista");
const vazio = document.getElementById("vazio");
const caixaErro = document.getElementById("erro");
const botaoCancelar = document.getElementById("cancelar");

// id do achado em edição; null quando o formulário está em modo de cadastro
let idEmEdicao = null;

function mostrarErro(mensagem, causa) {
  console.error(mensagem, causa ?? "");
  caixaErro.textContent = mensagem;
  caixaErro.hidden = false;
}

function limparErro() {
  caixaErro.textContent = "";
  caixaErro.hidden = true;
}

async function lerErro(resposta) {
  try {
    const corpo = await resposta.json();
    if (corpo && corpo.erro) return corpo.erro;
  } catch (_) {
    // corpo sem JSON: usa a mensagem padrão abaixo
  }
  return `A API respondeu ${resposta.status}`;
}

function desenharLista(achados) {
  lista.replaceChildren();
  vazio.hidden = achados.length > 0;
  for (const achado of achados) {
    const item = document.createElement("li");
    const oQue = document.createElement("span");
    oQue.className = "achado-oque";
    oQue.textContent = achado.oQue;
    const onde = document.createElement("span");
    onde.className = "achado-onde";
    onde.textContent = achado.onde;
    const editar = document.createElement("button");
    editar.type = "button";
    editar.className = "editar";
    editar.textContent = "editar";
    editar.addEventListener("click", () => comecarEdicao(achado));
    const devolvido = document.createElement("button");
    devolvido.type = "button";
    devolvido.className = "devolvido";
    devolvido.textContent = "devolvido";
    devolvido.addEventListener("click", () => devolverAchado(achado.id, devolvido));
    const acoes = document.createElement("div");
    acoes.className = "achado-acoes";
    acoes.append(editar, devolvido);
    item.append(oQue, onde, acoes);
    lista.append(item);
  }
}

async function carregarAchados() {
  try {
    const resposta = await fetch(`${API_URL}/achados`);
    if (!resposta.ok) {
      throw new Error(await lerErro(resposta));
    }
    desenharLista(await resposta.json());
  } catch (erro) {
    mostrarErro(`Não consegui carregar os achados: ${erro.message}`, erro);
  }
}

function comecarEdicao(achado) {
  limparErro();
  idEmEdicao = achado.id;
  campoOQue.value = achado.oQue;
  campoOnde.value = achado.onde;
  botao.textContent = "Salvar";
  botaoCancelar.hidden = false;
  campoOQue.focus();
}

function voltarAoCadastro() {
  idEmEdicao = null;
  formulario.reset();
  botao.textContent = "Registrar";
  botaoCancelar.hidden = true;
}

async function registrarAchado(evento) {
  evento.preventDefault();
  limparErro();
  botao.disabled = true;
  const editando = idEmEdicao !== null;
  try {
    const endereco = editando
      ? `${API_URL}/achados/${encodeURIComponent(idEmEdicao)}`
      : `${API_URL}/achados`;
    const resposta = await fetch(endereco, {
      method: editando ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        oQue: campoOQue.value,
        onde: campoOnde.value,
      }),
    });
    if (!resposta.ok) {
      throw new Error(await lerErro(resposta));
    }
    voltarAoCadastro();
    campoOQue.focus();
    await carregarAchados();
  } catch (erro) {
    const acao = editando ? "salvar a edição" : "registrar o achado";
    mostrarErro(`Não consegui ${acao}: ${erro.message}`, erro);
  } finally {
    botao.disabled = false;
  }
}

async function devolverAchado(id, botaoDevolvido) {
  limparErro();
  botaoDevolvido.disabled = true;
  try {
    const resposta = await fetch(`${API_URL}/achados/${encodeURIComponent(id)}`, {
      method: "DELETE",
    });
    if (!resposta.ok) {
      throw new Error(await lerErro(resposta));
    }
    await carregarAchados();
  } catch (erro) {
    botaoDevolvido.disabled = false;
    mostrarErro(`Não consegui marcar como devolvido: ${erro.message}`, erro);
  }
}

formulario.addEventListener("submit", registrarAchado);
botaoCancelar.addEventListener("click", () => {
  limparErro();
  voltarAoCadastro();
});
carregarAchados();
