// Codigo do app. Os componentes das telas (telas/*.xml) sao acessados pelo id.
//   Flow.ui.texto('id', 'novo texto')   Flow.ui.valor('campo')   Flow.ui.lista('lista', itens)
// Eventos:
//   Flow.ao('toque:id', fn)  Flow.ao('mudou:id', fn)  Flow.ao('item:lista', fn)  Flow.ao('tela:nome', fn)

var toques = 0;

Flow.ao('iniciar', function () {
  var vezes = Flow.ler('vezes', 0) + 1;
  Flow.salvar('vezes', vezes);
  Flow.ui.texto('txtVezes', 'Voce abriu o app ' + vezes + (vezes === 1 ? ' vez' : ' vezes'));
});

Flow.ao('toque:btnOla', function () {
  var nome = Flow.ui.valor('campoNome').trim();
  if (!nome) {
    Flow.toast('Digite seu nome primeiro');
    return;
  }
  Flow.ui.texto('txtTitulo', 'Ola, ' + nome + '!');
  Flow.vibrar(30);
});

Flow.ao('item:listaTarefas', function (i, item) {
  Flow.toast('Tarefa: ' + item.titulo);
});

Flow.ao('toque:btnContar', function () {
  toques++;
  Flow.ui.texto('txtContador', 'Toques: ' + toques);
});

Flow.ao('toque:btnInfo', function () {
  var i = Flow.info();
  Flow.toast((i.nome || 'App') + ' · Android ' + (i.android || '?') + (i.preview ? ' (preview)' : ''));
});
