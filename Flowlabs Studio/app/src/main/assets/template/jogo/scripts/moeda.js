// Script das moedas: gira e soma ponto quando o jogador encosta.
Flow.script('moeda', {
  atualizar: function (obj, jogo, dt) {
    obj.rotacao += 180 * dt;
  },
  aoColidir: function (obj, outro, jogo) {
    if (outro.tag !== 'jogador') return;
    jogo.var.pontos = (jogo.var.pontos || 0) + 1;
    Flow.vibrar(20);
    jogo.destruir(obj);
  }
});
