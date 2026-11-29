// Jogador 3D: anda com o joystick (ou setas/WASD) e pula com A (ou espaco).
Flow.script('jogador', {
  velocidade: 6,
  pulo: 9,

  iniciar: function (obj, jogo) {
    this.inicio = { x: obj.x, y: obj.y, z: obj.z };
  },

  atualizar: function (obj, jogo, dt) {
    var e = Flow.entrada;
    obj.vx = e.eixoX * this.velocidade;
    obj.vy = e.eixoY * this.velocidade;
    if (e.eixoX || e.eixoY) obj.rotacao = Math.atan2(e.eixoY, e.eixoX) * 180 / Math.PI;
    if (obj.noChao && e.pressionou('A')) { obj.vz = this.pulo; Flow.vibrar(15); }
    if (obj.z < -15) { obj.x = this.inicio.x; obj.y = this.inicio.y; obj.z = this.inicio.z; obj.vx = obj.vy = obj.vz = 0; }
    var placar = jogo.encontrar('Placar');
    if (placar) placar.texto('Moedas: ' + (jogo.var.pontos || 0));
  }
});
