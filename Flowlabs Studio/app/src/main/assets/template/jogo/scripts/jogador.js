// Script do Jogador (componente Script na cena).
// Funcoes: iniciar, atualizar(dt), aoColidir(outro), aoSeparar(outro), aoTocar(toque), aoDestruir
Flow.script('jogador', {
  velocidade: 190,
  pulo: 560,

  iniciar: function (obj, jogo) {
    this.inicioX = obj.x;
    this.inicioY = obj.y;
  },

  atualizar: function (obj, jogo, dt) {
    var e = Flow.entrada;
    obj.vx = e.eixoX * this.velocidade;
    if (e.eixoX < -0.1) obj.comps.sprite.inverterX = true;
    if (e.eixoX > 0.1) obj.comps.sprite.inverterX = false;

    // pular (botao A, espaco no teclado ou tocar na metade direita sem controles)
    if (obj.noChao && (e.pressionou('A') || e.tecla('ArrowUp'))) {
      obj.vy = -this.pulo;
      Flow.vibrar(15);
    }

    // caiu do mapa: volta para o inicio
    if (obj.y > 1400) {
      obj.x = this.inicioX; obj.y = this.inicioY; obj.vx = obj.vy = 0;
    }

    var placar = jogo.encontrar('Placar');
    if (placar) placar.texto('Moedas: ' + (jogo.var.pontos || 0));
  },

  aoColidir: function (obj, outro, jogo) {
    if (outro.tag === 'perigo') {
      Flow.vibrar(80);
      jogo.reiniciar();
      jogo.var.pontos = 0;
    }
  }
});
