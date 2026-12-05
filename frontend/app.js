const DESFAZER_MS = 5000;
const AVISO_MS = 3000;
const ESQUELETOS = 3;

const formulario = document.getElementById("form-achado");
const campoOQue = document.getElementById("oQue");
const campoOnde = document.getElementById("onde");
const botao = document.getElementById("enviar");
const botaoCancelar = document.getElementById("cancelar");
const caixaErro = document.getElementById("erro");
const campoBusca = document.getElementById("busca");
const lista = document.getElementById("lista");
const tituloLista = document.getElementById("lista-titulo");
const vazio = document.getElementById("vazio");
const textoVazio = document.getElementById("vazio-texto");
const contador = document.getElementById("contador");
const avisos = document.getElementById("avisos");
const modeloAchado = document.getElementById("tpl-achado");

// Estado da tela. Nunca é alterado no lugar: setEstado troca por uma cópia nova.
let estado = {
  achados: [],
  carregando: true,
  filtro: "",
  emEdicao: null, // id do achado em edição; null = formulário em modo de cadastro
  ocultos: [], // ids já "devolvidos" na tela, aguardando o fim do prazo de desfazer
};

// Devoluções em espera: id -> { timer, aviso }. O DELETE só sai quando o prazo acaba.
const pendentes = new Map();

function setEstado(mudanca, { animar = false } = {}) {
  estado = { ...estado, ...mudanca };
  desenhar(animar);
}

/* ---------- Utilidades ---------- */

function normalizar(texto) {
  return texto.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();
}

function prefereMenosMovimento() {
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

function achadosVisiveis() {
  const busca = normalizar(estado.filtro.trim());
  return estado.achados
    .filter((a) => !estado.ocultos.includes(a.id))
    .filter((a) => busca === "" || normalizar(`${a.oQue} ${a.onde}`).includes(busca));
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

function descreverFalha(erro) {
  return erro instanceof TypeError
    ? `sem resposta da API (${erro.message}). Veja o console para o motivo`
    : erro.message;
}

/* ---------- Erros e avisos ---------- */

function mostrarErro(mensagem, causa, tentarNovamente) {
  console.error(mensagem, causa ?? "");
  caixaErro.replaceChildren();
  const texto = document.createElement("span");
  texto.textContent = mensagem;
  caixaErro.append(texto);
  if (tentarNovamente) {
    const retry = document.createElement("button");
    retry.type = "button";
    retry.className = "btn btn-secundario";
    retry.textContent = "Tentar de novo";
    retry.addEventListener("click", () => {
      limparErro();
      tentarNovamente();
    });
    caixaErro.append(retry);
  }
  caixaErro.hidden = false;
}

function limparErro() {
  caixaErro.replaceChildren();
  caixaErro.hidden = true;
}

function criarAviso(mensagem, { rotuloAcao, aoAcionar, duracao = AVISO_MS } = {}) {
  const aviso = document.createElement("div");
  aviso.className = "aviso";
  const texto = document.createElement("span");
  texto.textContent = mensagem;
  aviso.append(texto);
  if (rotuloAcao) {
    const acao = document.createElement("button");
    acao.type = "button";
    acao.textContent = rotuloAcao;
    acao.addEventListener("click", aoAcionar);
    aviso.append(acao);
  }
  const barra = document.createElement("span");
  barra.className = "aviso-barra";
  barra.style.setProperty("--duracao-aviso", `${duracao}ms`);
  aviso.append(barra);
  avisos.append(aviso);
  return aviso;
}

function avisoRapido(mensagem) {
  const aviso = criarAviso(mensagem);
  setTimeout(() => aviso.remove(), AVISO_MS);
}

/* ---------- Desenho ---------- */

function textoContador() {
  if (estado.carregando) return "Carregando achados…";
  const total = estado.achados.length - estado.ocultos.length;
  if (total <= 0) return "Nenhum achado esperando o dono";
  const base = total === 1 ? "1 achado esperando o dono" : `${total} achados esperando o dono`;
  const naBusca = achadosVisiveis().length;
  return estado.filtro.trim() !== "" && naBusca !== total ? `${base} · ${naBusca} na busca` : base;
}

function criarItem(achado, indice, animar) {
  const item = modeloAchado.content.firstElementChild.cloneNode(true);
  item.querySelector(".achado-oque").textContent = achado.oQue;
  item.querySelector(".achado-onde span").textContent = achado.onde;
  if (animar) {
    item.classList.add("entra");
    item.style.setProperty("--i", Math.min(indice, 8));
  }
  const editar = item.querySelector(".editar");
  editar.setAttribute("aria-label", `Editar ${achado.oQue}`);
  editar.addEventListener("click", () => comecarEdicao(achado));
  const devolvido = item.querySelector(".devolvido");
  devolvido.setAttribute("aria-label", `Marcar ${achado.oQue} como devolvido`);
  devolvido.addEventListener("click", () => devolver(achado));
  return item;
}

function criarEsqueleto() {
  const item = document.createElement("li");
  item.className = "esqueleto";
  item.setAttribute("aria-hidden", "true");
  return item;
}

function desenhar(animar = false) {
  contador.textContent = textoContador();
  lista.setAttribute("aria-busy", String(estado.carregando));

  if (estado.carregando) {
    vazio.hidden = true;
    lista.replaceChildren(...Array.from({ length: ESQUELETOS }, criarEsqueleto));
    return;
  }

  const visiveis = achadosVisiveis();
  lista.replaceChildren(...visiveis.map((achado, i) => criarItem(achado, i, animar)));
  vazio.hidden = visiveis.length > 0;
  if (visiveis.length === 0) {
    textoVazio.textContent = estado.filtro.trim() !== ""
      ? "Nada encontrado para essa busca."
      : "Nenhum achado por aqui ainda. Achou algo? Registre ao lado.";
  }
}

/* ---------- API ---------- */

async function carregarAchados({ primeira = false } = {}) {
  try {
    const resposta = await fetch(`${API_URL}/achados`);
    if (!resposta.ok) {
      throw new Error(await lerErro(resposta));
    }
    setEstado({ achados: await resposta.json(), carregando: false }, { animar: primeira });
  } catch (erro) {
    setEstado({ carregando: false });
    mostrarErro(
      `Não consegui carregar os achados: ${descreverFalha(erro)}`,
      erro,
      () => {
        setEstado({ carregando: true });
        carregarAchados({ primeira: true });
      },
    );
  }
}

async function enviarAchado(evento) {
  evento.preventDefault();
  limparErro();
  if (!validarCampos()) return;

  const editando = estado.emEdicao !== null;
  botao.disabled = true;
  botao.setAttribute("aria-busy", "true");
  try {
    const endereco = editando
      ? `${API_URL}/achados/${encodeURIComponent(estado.emEdicao)}`
      : `${API_URL}/achados`;
    const resposta = await fetch(endereco, {
      method: editando ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ oQue: campoOQue.value, onde: campoOnde.value }),
    });
    if (!resposta.ok) {
      throw new Error(await lerErro(resposta));
    }
    voltarAoCadastro();
    campoOQue.focus();
    avisoRapido(editando ? "Achado atualizado." : "Achado registrado.");
    await carregarAchados();
  } catch (erro) {
    const acao = editando ? "salvar a edição" : "registrar o achado";
    mostrarErro(`Não consegui ${acao}: ${descreverFalha(erro)}`, erro);
  } finally {
    botao.disabled = false;
    botao.removeAttribute("aria-busy");
  }
}

async function confirmarDevolucao(achado) {
  const pendente = pendentes.get(achado.id);
  try {
    const resposta = await fetch(`${API_URL}/achados/${encodeURIComponent(achado.id)}`, {
      method: "DELETE",
    });
    if (!resposta.ok) {
      throw new Error(await lerErro(resposta));
    }
    pendentes.delete(achado.id);
    pendente?.aviso.remove();
    await carregarAchados();
    setEstado({ ocultos: estado.ocultos.filter((id) => id !== achado.id) });
  } catch (erro) {
    pendentes.delete(achado.id);
    pendente?.aviso.remove();
    setEstado({ ocultos: estado.ocultos.filter((id) => id !== achado.id) });
    mostrarErro(`Não consegui marcar como devolvido: ${descreverFalha(erro)}`, erro);
  }
}

/* ---------- Devolver com desfazer ---------- */

function devolver(achado) {
  if (pendentes.has(achado.id)) return;
  if (estado.emEdicao === achado.id) voltarAoCadastro();
  limparErro();
  setEstado({ ocultos: [...estado.ocultos, achado.id] });
  tituloLista.focus();

  const aviso = criarAviso(`“${achado.oQue}” marcado como devolvido.`, {
    rotuloAcao: "Desfazer",
    aoAcionar: () => desfazerDevolucao(achado.id),
    duracao: DESFAZER_MS,
  });
  const timer = setTimeout(() => confirmarDevolucao(achado), DESFAZER_MS);
  pendentes.set(achado.id, { timer, aviso });
}

function desfazerDevolucao(id) {
  const pendente = pendentes.get(id);
  if (!pendente) return;
  clearTimeout(pendente.timer);
  pendente.aviso.remove();
  pendentes.delete(id);
  setEstado({ ocultos: estado.ocultos.filter((x) => x !== id) });
}

window.addEventListener("beforeunload", (evento) => {
  if (pendentes.size > 0) {
    evento.preventDefault();
    evento.returnValue = "";
  }
});

/* ---------- Formulário ---------- */

function marcarCampo(campo, mensagem) {
  const aviso = document.getElementById(`erro-${campo.id}`);
  aviso.textContent = mensagem;
  aviso.hidden = mensagem === "";
  if (mensagem === "") {
    campo.removeAttribute("aria-invalid");
  } else {
    campo.setAttribute("aria-invalid", "true");
  }
}

function validarCampos() {
  const regras = [
    [campoOQue, "Conte o que é o objeto."],
    [campoOnde, "Conte onde ele foi achado."],
  ];
  let primeiroInvalido = null;
  for (const [campo, mensagem] of regras) {
    const invalido = campo.value.trim() === "";
    marcarCampo(campo, invalido ? mensagem : "");
    if (invalido && primeiroInvalido === null) primeiroInvalido = campo;
  }
  primeiroInvalido?.focus();
  return primeiroInvalido === null;
}

function comecarEdicao(achado) {
  limparErro();
  marcarCampo(campoOQue, "");
  marcarCampo(campoOnde, "");
  setEstado({ emEdicao: achado.id });
  campoOQue.value = achado.oQue;
  campoOnde.value = achado.onde;
  botao.textContent = "Salvar";
  botaoCancelar.hidden = false;
  formulario.scrollIntoView({ behavior: prefereMenosMovimento() ? "auto" : "smooth", block: "center" });
  campoOQue.focus({ preventScroll: true });
}

function voltarAoCadastro() {
  setEstado({ emEdicao: null });
  formulario.reset();
  marcarCampo(campoOQue, "");
  marcarCampo(campoOnde, "");
  botao.textContent = "Registrar";
  botaoCancelar.hidden = true;
}

formulario.addEventListener("submit", enviarAchado);
botaoCancelar.addEventListener("click", () => {
  limparErro();
  voltarAoCadastro();
  campoOQue.focus();
});
campoOQue.addEventListener("input", () => marcarCampo(campoOQue, ""));
campoOnde.addEventListener("input", () => marcarCampo(campoOnde, ""));
campoBusca.addEventListener("input", () => setEstado({ filtro: campoBusca.value }));

desenhar();
carregarAchados({ primeira: true });
