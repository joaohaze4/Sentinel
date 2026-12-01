// =====================================================
// SENTINEL - front-end
// Envia o formulário para a API Java (POST /api/analisar)
// e mostra o resultado na tela.
// =====================================================

const formulario = document.getElementById('formulario');
const botao = document.getElementById('botao');
const secaoResultado = document.getElementById('resultado');
const conteudo = document.getElementById('conteudo-resultado');
const esperado = document.getElementById('esperado');

const CORES = { SEM_ALERTAS: '#22c55e', BAIXO_RISCO: '#60a5fa', ATENCAO: '#f59e0b', ALTO_RISCO: '#ef4444' };
const NOMES_NIVEL = { ALTO: 'ALTO', MEDIO: 'MÉDIO', BAIXO: 'BAIXO' };
const PESO_NIVEL = { ALTO: 3, MEDIO: 2, BAIXO: 1 };

// nome de cada pedaço da linha digitável (o "trecho" que a API manda em cada alerta)
const TRECHOS = {
    BOLETO: ['banco e campo 1', 'campo 2', 'campo 3', 'dígito geral', 'vencimento e valor'],
    CONTA_DE_CONSUMO: ['bloco 1', 'bloco 2', 'bloco 3', 'bloco 4']
};

// quem prefere menos movimento (configuração do sistema) vê tudo sem animação
const semAnimacao = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

// Boletos, contas e Pix FICTÍCIOS (os mesmos do README e dos testes)
const EXEMPLOS = {
    valido:       { codigo: '34191.79001 10435.100473 91020.150008 7 16560000025000' },
    adulterado:   { codigo: '34191.79001 10735.100473 91020.150008 7 16560000025000' },
    trocado:      { codigo: '23791.79001 10435.100473 91020.150008 2 16560000025000', banco: '341', valor: '250,00' },
    desconhecido: { codigo: '99991.79006 10435.100473 91020.150008 5 16560000050000' },
    luz:          { codigo: '83650000001-0 87520048000-7 00000001234-4 56789012345-6', tipo: 'ENERGIA_E_GAS' },
    // código real de TELEFONE, mas a pessoa acha que é conta de luz
    contaFalsa:   { codigo: '84630000001-1 87520221000-6 00000001234-4 56789012345-6', tipo: 'ENERGIA_E_GAS' },

    pixValido:    { codigo: '00020126580014br.gov.bcb.pix01367d9f0335-8dcc-4054-9bf9-0c8b5a8e5b215204000053039865406250.005802BR5917LOJA EXEMPLO LTDA6006PALMAS62130509PEDIDO1236304405E',
                    beneficiario: 'Loja Exemplo' },
    // o valor foi trocado à mão de 250.00 para 950.00, sem refazer o CRC
    pixAlterado:  { codigo: '00020126580014br.gov.bcb.pix01367d9f0335-8dcc-4054-9bf9-0c8b5a8e5b215204000053039865406950.005802BR5917LOJA EXEMPLO LTDA6006PALMAS62130509PEDIDO1236304405E' },
    // código perfeito, mas vai para uma pessoa e não para a loja
    pixTrocado:   { codigo: '00020126440014br.gov.bcb.pix0122pagamentos@example.com5204000053039865406250.005802BR5914MARCOS P SOUZA6009SAO PAULO62130509PEDIDO12363048FEC',
                    beneficiario: 'Loja Exemplo', valor: '250,00' }
};


// ---------------- enviar ----------------

formulario.addEventListener('submit', async function (evento) {
    evento.preventDefault(); // não recarrega a página

    carregando(true);

    try {
        const resposta = await fetch('/api/analisar', {
            method: 'POST',
            body: new URLSearchParams(new FormData(formulario))
        });

        const dados = await resposta.json();

        if (!resposta.ok) {
            mostrarErro(dados.erro || 'Não foi possível analisar o código.');
            return;
        }

        mostrarResultado(dados);

    } catch (erro) {
        mostrarErro('Não consegui falar com o servidor. Ele está rodando?');
    } finally {
        carregando(false);
    }
});

function carregando(sim) {
    botao.disabled = sim;
    botao.textContent = sim ? 'Analisando...' : 'Analisar';
}


// ---------------- exemplos ----------------

document.querySelectorAll('.exemplo').forEach(function (botaoExemplo) {
    botaoExemplo.addEventListener('click', function () {
        const exemplo = EXEMPLOS[botaoExemplo.dataset.exemplo];

        formulario.reset();
        formulario.codigo.value = exemplo.codigo;
        formulario.banco.value = exemplo.banco || '';
        formulario.valor.value = exemplo.valor || '';
        formulario.tipo.value = exemplo.tipo || '';
        formulario.beneficiario.value = exemplo.beneficiario || '';
        esperado.open = Boolean(exemplo.banco || exemplo.valor || exemplo.tipo || exemplo.beneficiario);

        formulario.requestSubmit(); // já analisa
    });
});


// ---------------- mostrar na tela ----------------
// Tudo é montado com createElement + textContent (nunca innerHTML com dados).
// Assim, mesmo que viesse um texto malicioso, ele aparece como texto e não vira código (XSS).

function criar(tag, classe, texto) {
    const elemento = document.createElement(tag);
    if (classe) elemento.className = classe;
    if (texto !== undefined) elemento.textContent = texto;
    return elemento;
}

const NOMES_TIPO = {
    BOLETO: 'boleto bancário',
    CONTA_DE_CONSUMO: 'conta de consumo / tributo',
    PIX: 'pix copia e cola'
};

function mostrarResultado(r) {
    conteudo.replaceChildren();

    // tipo + selo + recomendação
    conteudo.append(criar('span', 'tipo-documento', NOMES_TIPO[r.tipo] || r.tipo));
    conteudo.append(criar('span', 'selo selo--' + r.classificacao, r.classificacaoTexto));
    conteudo.append(criar('p', 'recomendacao', r.recomendacao));

    conteudo.append(criarMedidor(r));

    // Pix: o destaque é PARA QUEM vai o dinheiro. Boleto e conta: a linha com o pedaço errado pintado.
    if (r.tipo === 'PIX') {
        conteudo.append(criarDestinoPix(r));
    } else {
        conteudo.append(criarLinhaVisual(r));
    }

    conteudo.append(criarDados(r));
    conteudo.append(criarAlertas(r));

    // observações: coisas que o usuário preencheu e que não se aplicam (não são risco)
    (r.observacoes || []).forEach(function (observacao) {
        conteudo.append(criar('p', 'observacao', 'ℹ ' + observacao));
    });

    conteudo.append(criar('p', 'aviso', '⚠ ' + r.aviso));

    exibirSecao();
}


// ---------- medidor de risco animado ----------
// A barra tem um degradê verde → amarelo → vermelho por baixo e uma "cortina" escura por cima.
// A cortina encolhe até a pontuação, revelando a cor, enquanto o número sobe de 0 até o valor final.

function criarMedidor(r) {
    const bloco = criar('div', 'bloco-medidor');

    const medidor = criar('div', 'medidor');
    medidor.setAttribute('role', 'meter');
    medidor.setAttribute('aria-valuemin', '0');
    medidor.setAttribute('aria-valuemax', '100');
    medidor.setAttribute('aria-valuenow', String(r.pontuacao));
    medidor.setAttribute('aria-label', 'pontuação de risco');

    const cortina = criar('div', 'medidor__cortina');
    medidor.append(cortina);

    const legenda = criar('div', 'medidor__legenda');
    const numero = criar('strong', 'medidor__numero', '0');
    numero.style.color = CORES[r.classificacao];
    legenda.append(criar('span', null, 'pontuação de risco'));
    const placar = criar('span');
    placar.append(numero, criar('span', 'medidor__total', '/100'));
    legenda.append(placar);

    bloco.append(legenda, medidor);

    const alvo = Math.max(r.pontuacao, 3); // um fiozinho de verde mesmo quando é 0

    if (semAnimacao) {
        cortina.style.width = (100 - alvo) + '%';
        numero.textContent = r.pontuacao;
        return bloco;
    }

    const duracao = 1100;
    const inicio = performance.now();

    function quadro(agora) {
        const t = Math.min((agora - inicio) / duracao, 1);
        const suave = 1 - Math.pow(1 - t, 3); // começa rápido e desacelera no fim

        cortina.style.width = (100 - alvo * suave) + '%';
        numero.textContent = Math.round(r.pontuacao * suave);

        if (t < 1) requestAnimationFrame(quadro);
    }
    requestAnimationFrame(quadro);

    return bloco;
}


// ---------- linha digitável com o pedaço errado pintado ----------

function criarLinhaVisual(r) {
    const nomes = TRECHOS[r.tipo] || [];
    const pedacos = r.documento.linhaFormatada.split(' ');

    // para cada pedaço, o alerta mais grave que aponta para ele
    const piorPorTrecho = {};
    r.alertas.forEach(function (alerta) {
        if (alerta.trecho == null) return;
        const atual = piorPorTrecho[alerta.trecho];
        if (!atual || PESO_NIVEL[alerta.nivel] > PESO_NIVEL[atual.nivel]) {
            piorPorTrecho[alerta.trecho] = alerta;
        }
    });

    const bloco = criar('div', 'linha-visual');
    bloco.append(criar('span', 'linha-visual__titulo', 'Linha digitável'));

    const lista = criar('ol', 'pedacos');

    pedacos.forEach(function (texto, i) {
        const numero = i + 1;
        const alerta = piorPorTrecho[numero];
        const item = criar('li', 'pedaco ' + (alerta ? 'pedaco--' + alerta.nivel : 'pedaco--ok'));
        item.dataset.trecho = numero;

        item.append(criar('span', 'pedaco__numeros', texto));

        const rotulo = criar('span', 'pedaco__rotulo');
        rotulo.append(criar('span', 'pedaco__icone', alerta ? '✗' : '✓'));
        rotulo.append(document.createTextNode(' ' + (nomes[i] || 'parte ' + numero)));
        item.append(rotulo);

        if (alerta) {
            item.title = alerta.titulo;
            item.style.animationDelay = (0.9 + i * 0.08) + 's';
        }

        lista.append(item);
    });

    bloco.append(lista);

    const temErro = Object.keys(piorPorTrecho).length > 0;
    bloco.append(criar('p', 'linha-visual__dica', temErro
        ? 'O pedaço pintado é onde o Sentinel achou o problema.'
        : 'Todos os pedaços conferem.'));

    return bloco;
}


// ---------- Pix: para quem vai o dinheiro ----------

function criarDestinoPix(r) {
    const d = r.documento;
    const cartao = criar('div', 'destino destino--' + r.classificacao);

    cartao.append(criar('span', 'destino__titulo', 'Este Pix vai para'));
    cartao.append(criar('strong', 'destino__nome', d.nome || 'nome não informado'));

    const detalhes = [];
    if (d.cidade) detalhes.push(d.cidade);
    if (d.chave) {
        // "chave aleatória" já tem a palavra chave; os outros viram "chave CPF", "chave e-mail"...
        const tipo = d.tipoChaveNome.startsWith('chave') ? d.tipoChaveNome : 'chave ' + d.tipoChaveNome;
        detalhes.push(tipo + ': ' + d.chave);
    }
    if (d.dinamico) detalhes.push('Pix dinâmico (dados finais vêm na hora de pagar)');
    cartao.append(criar('span', 'destino__detalhe', detalhes.join(' · ')));

    if (d.valorFormatado) {
        cartao.append(criar('span', 'destino__valor', d.valorFormatado));
    }

    return cartao;
}


// ---------- dados do documento ----------

function criarDados(r) {
    const d = r.documento;
    const lista = criar('dl', 'dados');

    if (r.tipo === 'PIX') {
        adicionarDado(lista, 'Valor', d.valorFormatado || 'não definido no código (você digita na hora)');
        adicionarDado(lista, 'Tipo', d.dinamico ? 'dinâmico (cobrança online)' : 'estático');
        if (d.txid && d.txid !== '***') adicionarDado(lista, 'Identificador', d.txid, true);
        adicionarDado(lista, 'Conferência (CRC)', d.crcConfere
            ? d.crcInformado + ' ✓ confere'
            : (d.crcInformado || 'ausente') + ' ✗ a conta dá ' + d.crcCalculado, true);
    } else if (r.tipo === 'CONTA_DE_CONSUMO') {
        adicionarDado(lista, 'Tipo de conta', d.segmentoCodigo + ' (' + (d.segmentoNome || 'segmento inexistente') + ')');
        adicionarDado(lista, 'Empresa', d.empresaFormatada);
        adicionarDado(lista, 'Valor', d.valorFormatado || 'não definido no código');
        adicionarDado(lista, 'Vencimento', 'não vem no código (confira na conta)');
    } else {
        adicionarDado(lista, 'Banco', d.banco + ' (' + (d.bancoNome || 'banco não identificado') + ')');
        adicionarDado(lista, 'Valor', d.valorFormatado || 'não definido no código');
        adicionarDado(lista, 'Vencimento', descreverVencimento(d));
    }
    return lista;
}

function adicionarDado(lista, rotulo, valor, monoespacado) {
    lista.append(criar('dt', null, rotulo));
    lista.append(criar('dd', monoespacado ? 'mono' : null, valor));
}

function descreverVencimento(b) {
    if (!b.vencimento) return 'sem vencimento';

    const dias = b.diasParaVencer;
    let quando;

    if (dias === 0) quando = 'vence hoje';
    else if (dias > 0) quando = 'daqui a ' + dias + ' dia(s)';
    else quando = 'venceu há ' + (-dias) + ' dia(s)';

    return b.vencimentoFormatado + ' (' + quando + ')';
}


// ---------- alertas ----------

function criarAlertas(r) {
    const bloco = criar('div', 'bloco-alertas');
    bloco.append(criar('h3', 'subtitulo', 'Alertas'));

    if (r.alertas.length === 0) {
        bloco.append(criar('p', 'nenhum', '✔ Nenhum alerta encontrado.'));
        return bloco;
    }

    const nomes = TRECHOS[r.tipo] || [];
    const ul = criar('ul', 'alertas');

    r.alertas.forEach(function (alerta, i) {
        const li = criar('li', 'alerta alerta--' + alerta.nivel);
        li.style.animationDelay = (0.25 + i * 0.12) + 's'; // um de cada vez
        li.append(criar('span', 'nivel', NOMES_NIVEL[alerta.nivel] || alerta.nivel));

        const texto = criar('div');
        texto.append(criar('strong', null, alerta.titulo));
        texto.append(criar('p', null, alerta.detalhe));

        if (alerta.trecho != null) {
            texto.append(criar('span', 'alerta__trecho', '↑ ' + (nomes[alerta.trecho - 1] || 'parte ' + alerta.trecho)));
            ligarAoPedaco(li, alerta.trecho);
        }

        li.append(texto);
        ul.append(li);
    });

    bloco.append(ul);
    return bloco;
}

// passar o mouse (ou o foco do teclado) num alerta acende o pedaço da linha que ele aponta
function ligarAoPedaco(li, trecho) {
    li.tabIndex = 0;

    function acender(sim) {
        const pedaco = conteudo.querySelector('.pedaco[data-trecho="' + trecho + '"]');
        if (pedaco) pedaco.classList.toggle('pedaco--foco', sim);
    }

    li.addEventListener('mouseenter', function () { acender(true); });
    li.addEventListener('mouseleave', function () { acender(false); });
    li.addEventListener('focus', function () { acender(true); });
    li.addEventListener('blur', function () { acender(false); });
}


function mostrarErro(mensagem) {
    conteudo.replaceChildren(criar('p', 'erro', mensagem));
    exibirSecao();
}

function exibirSecao() {
    secaoResultado.classList.remove('escondido');
    secaoResultado.scrollIntoView({ behavior: semAnimacao ? 'auto' : 'smooth', block: 'start' });
}
