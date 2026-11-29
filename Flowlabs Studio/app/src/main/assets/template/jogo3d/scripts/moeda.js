// Moeda 3D: gira e soma ponto quando o jogador encosta.
Flow.script('moeda', {
  iniciar: function (obj) { this.base = obj.z; },
  atualizar: function (obj, jogo, dt) {
    obj.rotacao += 120 * dt;
    obj.z = this.base + Math.sin(jogo.tempo * 3 + obj.x) * 0.15;
  },
  aoColidir: function (obj, outro, jogo) {
    if (outro.tag !== 'jogador') return;
    jogo.var.pontos = (jogo.var.pontos || 0) + 1;
    Flow.vibrar(20);
    jogo.destruir(obj);
  }
});
