// Jogador 3D. O componente "personagem" ja cuida de andar (joystick), correr (B),
// pular (A) e das animacoes (parado/andar/correr/pular). Aqui fica o resto do jogo.
Flow.script('jogador', {
  iniciar: function (obj, jogo) {
    this.inicio = { x: obj.x, y: obj.y, z: obj.z };
  },

  atualizar: function (obj, jogo, dt) {
    // botao C: soco (animacao pronta "atacar" por 0.6 s)
    if (Flow.entrada.pressionou('C')) obj.tocarAnimacao('atacar', true, 0.6);
    // caiu do mapa: volta para o inicio
    if (obj.z < -15) { obj.x = this.inicio.x; obj.y = this.inicio.y; obj.z = this.inicio.z; obj.vx = obj.vy = obj.vz = 0; }
    var placar = jogo.encontrar('Placar');
    if (placar) placar.texto('Moedas: ' + (jogo.var.pontos || 0));
  }
});
