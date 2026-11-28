/* Efeitos visuais escolhidos em Aparência › Efeitos:
   • fundo: bolhas, brilhos, neve, estrelas, corações (ou automático pelo tema / nenhum)
   • ao tocar: onda, brilho ou nada
   • comemoração: partículas ao salvar/criar
   Tudo em partículas pequenas no fundo (só transform/opacity, sem vidro) — não pisca. */
(function () {
  let made = '';
  const rnd = (a, b) => a + Math.random() * (b - a);

  RS.FX_BG = [
    ['auto', 'Automático', 'Do tema (Coca: bolhas)'],
    ['nenhum', 'Nenhum', 'Fundo limpo'],
    ['bolhas', 'Bolhas', 'Sobem devagar'],
    ['brilhos', 'Brilhos', 'Piscam suave'],
    ['neve', 'Neve', 'Flocos caindo'],
    ['estrelas', 'Estrelas', 'Cometas no céu'],
    ['coracoes', 'Corações', 'Flutuando']
  ];
  RS.FX_TOUCH = [['onda', 'Onda'], ['brilho', 'Brilho'], ['nenhum', 'Nenhum']];

  function mode() {
    const s = RS.store.settings, cp = RS.store.compatInfo ? RS.store.compatInfo() : {};
    if (s.a11y.reduceMotion || cp.lite) return 'nenhum';
    const m = s.fxBg || 'auto';
    if (m === 'auto') return RS.store.isCoca() ? 'bolhas' : 'nenhum';
    return m;
  }

  function particles(m) {
    let html = '';
    const n = { bolhas: 22, brilhos: 26, neve: 34, estrelas: 18, coracoes: 14 }[m] || 0;
    for (let i = 0; i < n; i++) {
      const size = m === 'neve' ? rnd(3, 8) : m === 'brilhos' ? rnd(2, 5) : m === 'estrelas' ? rnd(1.5, 3.5) : m === 'coracoes' ? rnd(10, 20) : rnd(6, 22);
      const dur = m === 'neve' ? rnd(9, 18) : m === 'brilhos' ? rnd(2.5, 5) : m === 'estrelas' ? rnd(5, 11) : m === 'coracoes' ? rnd(10, 18) : rnd(7, 16);
      const top = m === 'brilhos' || m === 'estrelas' ? `top:${rnd(0, 92)}%;` : '';
      html += `<i style="left:${rnd(0, 100)}%;${top}width:${size}px;height:${size}px;animation-duration:${dur}s;animation-delay:-${rnd(0, dur)}s">${m === 'coracoes' ? '♥' : ''}</i>`;
    }
    return html;
  }

  /* Pequena explosão de partículas (onde tocou ou no centro) */
  function spray(x, y, count, spread, life) {
    const layer = document.createElement('div');
    layer.className = 'fx-spray';
    const m = mode();
    for (let i = 0; i < count; i++) {
      const b = document.createElement('i');
      const s = rnd(4, 10), a = Math.random() * Math.PI * 2, d = rnd(spread * .4, spread);
      b.style.cssText = `left:${x}px;top:${y}px;width:${s}px;height:${s}px;transition-duration:${life}ms`;
      if (m === 'coracoes') { b.textContent = '♥'; b.classList.add('h'); }
      layer.appendChild(b);
      requestAnimationFrame(() => requestAnimationFrame(() => { b.style.transform = `translate(${Math.cos(a) * d}px,${Math.sin(a) * d - spread * .3}px) scale(.6)`; b.style.opacity = '0'; }));
    }
    document.body.appendChild(layer);
    setTimeout(() => layer.remove(), life + 120);
  }

  RS.fx = {
    update() {
      const box = document.getElementById('bubbles');
      if (!box) return;
      const m = mode();
      box.dataset.fx = m;
      box.classList.toggle('on', m !== 'nenhum');
      if (m === 'nenhum') { box.innerHTML = ''; made = ''; return; }
      if (made === m) return;
      made = m;
      box.innerHTML = particles(m);
    },
    /* Comemoração ao salvar/criar */
    burst(x, y) {
      const s = RS.store.settings;
      if (s.fxCelebrate === false || s.a11y.reduceMotion) return;
      spray(x, y, 16, 110, 750);
    },
    /* Efeito "Brilho" ao tocar */
    tap(x, y) { spray(x, y, 7, 34, 420); },
    preview() { made = ''; this.update(); }
  };
})();
