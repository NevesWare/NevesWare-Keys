/*
 * Vista 3D do editor de cena (estilo Unity): camera orbital por toque, gizmo de mover/girar/escalar,
 * selecao tocando no objeto, grade, esqueletos visiveis e previa das animacoes.
 * Coordenadas da cena: x direita, y frente (chao), z altura  ->  three: (x, z, y).
 */
(function (G) {
  'use strict';
  var RAD = Math.PI / 180;

  function Vista3D(op) {
    var T = G.THREE;
    var self = this;
    this.op = op;
    this.ok = !!(T && T.WebGLRenderer);
    if (!this.ok) return;
    var cv = this.cv = document.createElement('canvas');
    cv.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:none;touch-action:none';
    op.pai.appendChild(cv);
    var r = this.r = new T.WebGLRenderer({ canvas: cv, antialias: true });
    r.setPixelRatio(Math.min(G.devicePixelRatio || 1, 2));
    r.shadowMap.enabled = true;
    var s = this.s = new T.Scene();
    this.cam = new T.PerspectiveCamera(55, 1, 0.05, 2000);
    s.add(new T.HemisphereLight(0xffffff, 0x404050, 0.7));
    var sol = new T.DirectionalLight(0xffffff, 0.8);
    sol.position.set(10, 20, 12); sol.castShadow = true;
    sol.shadow.mapSize.set(1024, 1024);
    var sc = sol.shadow.camera; sc.left = -30; sc.right = 30; sc.top = 30; sc.bottom = -30;
    s.add(sol);
    this.grade = new T.GridHelper(60, 60, 0x666677, 0x2a2a33);
    s.add(this.grade);
    var eixos = new T.AxesHelper(1.2); eixos.position.y = 0.01; s.add(eixos);
    this.raiz = new T.Group(); s.add(this.raiz);
    this.objs = {};
    this.orbita = { alvo: new T.Vector3(0, 0.8, 0), yaw: 0.6, pitch: 0.55, dist: 16 };
    this.esqueletos = false;
    this.animar = true;
    // gizmo
    var tc = this.tc = new T.TransformControls(this.cam, cv);
    tc.setSize(1.25);
    tc.addEventListener('dragging-changed', function (e) {
      self.arrastando = e.value;
      if (!e.value && self.tc.object) self.aplicarGizmo(true);
    });
    tc.addEventListener('objectChange', function () { self.aplicarGizmo(false); });
    s.add(tc);
    this.modo('translate');
    this.ligarToques();
    this.ultimo = Date.now();
  }

  Vista3D.prototype.mostrar = function (sim) {
    if (!this.ok) return;
    this.cv.style.display = sim ? 'block' : 'none';
    this.visivel = sim;
    if (sim) this.redimensionar();
  };

  Vista3D.prototype.redimensionar = function () {
    if (!this.ok || !this.visivel) return;
    var w = this.cv.clientWidth, h = this.cv.clientHeight;
    if (!w || !h) return;
    this.r.setSize(w, h, false);
    this.cam.aspect = w / h;
    this.cam.updateProjectionMatrix();
  };

  /** Recria os objetos que mudaram (compara o JSON dos componentes). */
  Vista3D.prototype.sincronizar = function () {
    if (!this.ok) return;
    var T = G.THREE, self = this, cena = this.op.cena();
    this.s.background = new T.Color(cena.fundo || '#101018');
    var vivos = {};
    (cena.objetos || []).forEach(function (o) {
      vivos[o.id] = 1;
      var chave = JSON.stringify(o.componentes || []);
      var atual = self.objs[o.id];
      if (atual && atual.chave === chave) { atual.def = o; return; }
      if (atual) self.remover(o.id);
      var comps = {};
      (o.componentes || []).forEach(function (k) { if (!comps[k.tipo]) comps[k.tipo] = k; });
      var item = { chave: chave, def: o };
      if (comps.malha || comps.modelo || comps.boneco || comps.terreno || comps.luz) {
        item.r = Flow.d3.construir(comps, self.op.base, function (msg) { if (self.op.erro) self.op.erro(msg); });
        item.obj = item.r.obj;
        if (comps.luz && !comps.malha && !comps.modelo && !comps.boneco && !comps.terreno) {
          // marcador da luz (para ver e tocar): bolinha da cor da luz + raios
          var cor = new T.Color(comps.luz.cor || '#ffffff');
          var mk = new T.Mesh(new T.SphereGeometry(0.22, 12, 8), new T.MeshBasicMaterial({ color: cor }));
          var aro = new T.Mesh(new T.IcosahedronGeometry(0.42, 0), new T.MeshBasicMaterial({ color: cor, wireframe: true }));
          mk.add(aro);
          if (comps.luz.luz === 'spot' || comps.luz.luz === 'direcional') {
            var pts = [new T.Vector3(0, 0, 0), new T.Vector3(comps.luz.luz === 'direcional' ? -0.6 : 0, -2, comps.luz.luz === 'direcional' ? -0.4 : 0)];
            mk.add(new T.Line(new T.BufferGeometry().setFromPoints(pts), new T.LineBasicMaterial({ color: cor })));
          }
          item.obj.add(mk);
        }
        item.r.aoPronto(function () {
          if (self.objs[o.id] !== item) return;
          self.esqueleto(item);
          if (self.op.aoCarregar) self.op.aoCarregar(o);
        });
      } else if (comps.texto && comps.texto.fixoNaTela) {
        return; // HUD: nao aparece no mundo
      } else {
        // objeto sem malha (vazio, som, particulas): marcador
        var g = new T.Group();
        var m = new T.Mesh(new T.OctahedronGeometry(0.25), new T.MeshBasicMaterial({ color: comps.som ? 0x7fd3ff : comps.particulas ? 0xffd27a : 0xffffff, wireframe: true }));
        g.add(m);
        item.obj = g;
      }
      item.obj.traverse(function (c) { c.userData.idFlow = o.id; });
      self.raiz.add(item.obj);
      self.objs[o.id] = item;
    });
    Object.keys(this.objs).forEach(function (id) { if (!vivos[id]) self.remover(id); });
    this.posicionar();
  };

  Vista3D.prototype.remover = function (id) {
    var it = this.objs[id];
    if (!it) return;
    if (this.tc.object === it.obj) this.tc.detach();
    if (it.ajudante) this.s.remove(it.ajudante);
    this.raiz.remove(it.obj);
    delete this.objs[id];
  };

  Vista3D.prototype.esqueleto = function (item) {
    var T = G.THREE;
    if (item.ajudante) { this.s.remove(item.ajudante); item.ajudante = null; }
    if (!this.esqueletos || !item.r || !item.r.modelo) return;
    var tem = false;
    item.r.modelo.traverse(function (o) { if (o.isBone) tem = true; });
    if (!tem) return;
    var h = new T.SkeletonHelper(item.r.modelo);
    h.material.linewidth = 2;
    item.ajudante = h;
    this.s.add(h);
  };

  Vista3D.prototype.mostrarEsqueletos = function (sim) {
    this.esqueletos = sim;
    var self = this;
    Object.keys(this.objs).forEach(function (id) { self.esqueleto(self.objs[id]); });
  };

  /** Posicao/rotacao/escala da definicao -> objeto 3D. */
  Vista3D.prototype.posicionar = function () {
    var self = this;
    Object.keys(this.objs).forEach(function (id) {
      var it = self.objs[id], o = it.def;
      if (self.arrastando && self.tc.object === it.obj) return;
      it.obj.position.set(o.x || 0, o.z || 0, o.y || 0);
      it.obj.rotation.set(0, -(o.rotacao || 0) * RAD, 0);
      it.obj.scale.set(o.escalaX == null ? 1 : o.escalaX, o.escalaZ == null ? 1 : o.escalaZ, o.escalaY == null ? 1 : o.escalaY);
      it.obj.visible = o.ativo !== false || true;
      it.obj.traverse(function (c) { if (c.material && c.material.opacity !== undefined && !c.isLine) { c.material.transparent = o.ativo === false; c.material.opacity = o.ativo === false ? 0.35 : 1; } });
    });
  };

  /** Gizmo -> definicao (fim = soltou o dedo: salva). */
  Vista3D.prototype.aplicarGizmo = function (fim) {
    var obj = this.tc.object;
    if (!obj) return;
    var id = obj.userData.idFlow, it = this.objs[id];
    if (!it) return;
    var o = it.def;
    var r2 = function (v) { return Math.round(v * 1000) / 1000; };
    o.x = r2(obj.position.x); o.y = r2(obj.position.z); o.z = r2(obj.position.y);
    o.rotacao = Math.round(-obj.rotation.y / RAD * 10) / 10;
    o.escalaX = r2(obj.scale.x); o.escalaZ = r2(obj.scale.y); o.escalaY = r2(obj.scale.z);
    if (this.op.aoMover) this.op.aoMover(o, fim);
  };

  Vista3D.prototype.selecionar = function (def) {
    if (!this.ok) return;
    var it = def && this.objs[def.id];
    if (it && this.modoAtual !== 'nenhum') this.tc.attach(it.obj); else this.tc.detach();
  };

  /** translate | rotate | scale | nenhum */
  Vista3D.prototype.modo = function (m) {
    this.modoAtual = m;
    if (m === 'nenhum') { this.tc.detach(); return; }
    this.tc.setMode(m);
    // o motor gira so em volta do eixo vertical
    this.tc.showX = m !== 'rotate'; this.tc.showZ = m !== 'rotate'; this.tc.showY = true;
    var def = this.op.sel();
    this.selecionar(def);
  };

  Vista3D.prototype.encaixe = function (sim) {
    this.tc.setTranslationSnap(sim ? 0.5 : null);
    this.tc.setRotationSnap(sim ? 15 * RAD : null);
    this.tc.setScaleSnap(sim ? 0.1 : null);
  };

  Vista3D.prototype.vistaPronta = function (nome) {
    var o = this.orbita;
    if (nome === 'topo') { o.pitch = 1.55; o.yaw = 0; }
    else if (nome === 'frente') { o.pitch = 0.05; o.yaw = 0; }
    else if (nome === 'lado') { o.pitch = 0.05; o.yaw = Math.PI / 2; }
    else { o.pitch = 0.55; o.yaw = 0.6; }
  };

  Vista3D.prototype.focar = function (def) {
    var T = G.THREE;
    if (!def) { this.orbita.alvo.set(0, 0.8, 0); this.orbita.dist = 16; return; }
    var it = this.objs[def.id];
    this.orbita.alvo.set(def.x || 0, def.z || 0, def.y || 0);
    if (it) {
      var b = new T.Box3().setFromObject(it.obj), tam = new T.Vector3();
      b.getSize(tam);
      this.orbita.dist = Math.max(3, Math.max(tam.x, tam.y, tam.z) * 2.8);
    }
  };

  Vista3D.prototype.animador = function (id) { var it = this.objs[id]; return it && it.r ? it.r.animador : null; };
  Vista3D.prototype.info = function (id) { var it = this.objs[id]; return it ? it.r : null; };

  Vista3D.prototype.desenhar = function () {
    if (!this.ok || !this.visivel) return;
    var agora = Date.now(), dt = Math.min(0.1, (agora - this.ultimo) / 1000), self = this;
    this.ultimo = agora;
    this.posicionar();
    if (this._pinc) this.esculpir(dt);
    if (this.anel) this.anel.visible = !!this.pincel;
    if (this.animar) Object.keys(this.objs).forEach(function (id) { var a = self.animador(id); if (a) a.atualizar(dt); });
    var o = this.orbita, c = this.cam;
    var cp = Math.cos(o.pitch);
    c.position.set(o.alvo.x + Math.sin(o.yaw) * cp * o.dist, o.alvo.y + Math.sin(o.pitch) * o.dist, o.alvo.z + Math.cos(o.yaw) * cp * o.dist);
    c.lookAt(o.alvo);
    this.grade.visible = this.op.grade();
    this.r.render(this.s, c);
  };

  // ---------- toques: 1 dedo gira, 2 dedos pinca/arrasta, toque curto seleciona ----------
  Vista3D.prototype.ligarToques = function () {
    var self = this, cv = this.cv, T = G.THREE;
    var toques = {}, g = null;
    function p(e) { var r = cv.getBoundingClientRect(); return { x: e.clientX - r.left, y: e.clientY - r.top }; }
    cv.addEventListener('pointerdown', function (e) {
      try { cv.setPointerCapture(e.pointerId); } catch (x) { }
      toques[e.pointerId] = p(e);
      var ids = Object.keys(toques);
      if (ids.length === 1 && self.pincel) {
        var hit = self.acharTerreno(toques[e.pointerId]);
        if (hit) { self._pinc = hit; g = { tipo: 'esculpir' }; return; }
      }
      if (ids.length === 2 && self._pinc) { self._pinc = null; }
      if (ids.length === 2) {
        var a = toques[ids[0]], b = toques[ids[1]];
        g = { tipo: 'pinca', d: Math.hypot(a.x - b.x, a.y - b.y), dist: self.orbita.dist, meio: { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 }, alvo: self.orbita.alvo.clone() };
      } else g = { tipo: 'girar', ini: p(e), yaw: self.orbita.yaw, pitch: self.orbita.pitch, moveu: false };
    });
    cv.addEventListener('pointermove', function (e) {
      if (self.pincel && !g) { var h0 = self.acharTerreno(p(e)); if (h0) self.mostrarAnel(h0.ponto); }
      if (!toques[e.pointerId] || !g || self.arrastando) return;
      toques[e.pointerId] = p(e);
      var ids = Object.keys(toques);
      if (g.tipo === 'esculpir') { var h1 = self.acharTerreno(toques[e.pointerId]); if (h1 && self._pinc) { self._pinc.ponto = h1.ponto; self.mostrarAnel(h1.ponto); } return; }
      if (g.tipo === 'pinca' && ids.length >= 2) {
        var a = toques[ids[0]], b = toques[ids[1]];
        var d = Math.hypot(a.x - b.x, a.y - b.y);
        self.orbita.dist = Math.max(1, Math.min(400, g.dist * g.d / Math.max(10, d)));
        var meio = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
        var k = self.orbita.dist / Math.max(200, cv.clientHeight) * 1.2;
        var dir = new T.Vector3(), cima = new T.Vector3(0, 1, 0), direita = new T.Vector3();
        self.cam.getWorldDirection(dir); direita.crossVectors(dir, cima).normalize();
        var frente = new T.Vector3(dir.x, 0, dir.z).normalize();
        self.orbita.alvo.copy(g.alvo).addScaledVector(direita, -(meio.x - g.meio.x) * k).addScaledVector(frente, (meio.y - g.meio.y) * k);
      } else if (g.tipo === 'girar') {
        var q = toques[e.pointerId];
        if (Math.abs(q.x - g.ini.x) + Math.abs(q.y - g.ini.y) > 6) g.moveu = true;
        self.orbita.yaw = g.yaw - (q.x - g.ini.x) * 0.008;
        self.orbita.pitch = Math.max(-0.2, Math.min(1.56, g.pitch + (q.y - g.ini.y) * 0.006));
      }
    });
    function soltar(e) {
      var q = toques[e.pointerId];
      delete toques[e.pointerId];
      if (!g) return;
      var gg = g;
      if (!Object.keys(toques).length) g = null;
      if (gg.tipo === 'esculpir') { var pc = self._pinc; self._pinc = null; if (pc && pc.mudou && self.op.aoEsculpir) self.op.aoEsculpir(pc.def); return; }
      if (gg.tipo === 'girar' && !gg.moveu && !self.arrastando && q && e.type === 'pointerup') self.tocar(q);
    }
    cv.addEventListener('pointerup', soltar);
    cv.addEventListener('pointercancel', soltar);
    cv.addEventListener('wheel', function (e) { self.orbita.dist = Math.max(1, Math.min(400, self.orbita.dist * (e.deltaY > 0 ? 1.12 : 0.89))); e.preventDefault(); }, { passive: false });
  };

  /** Raio do dedo no terreno do objeto selecionado (pincel.id). */
  Vista3D.prototype.acharTerreno = function (q) {
    var T = G.THREE, it = this.objs[this.pincel && this.pincel.id];
    if (!it || !it.r || !it.r.terreno) return null;
    var m = new T.Vector2(q.x / this.cv.clientWidth * 2 - 1, -(q.y / this.cv.clientHeight) * 2 + 1);
    var ray = new T.Raycaster(); ray.setFromCamera(m, this.cam);
    var h = ray.intersectObject(it.r.terreno, false)[0];
    if (!h) return null;
    var def = it.def, tr = null;
    (def.componentes || []).forEach(function (k) { if (k.tipo === 'terreno' && !tr) tr = k; });
    if (!tr) return null;
    var alvo = Flow.d3.alturaTerreno(def, tr, h.point.x, h.point.z);
    return { ponto: h.point.clone(), item: it, def: def, tr: tr, alvoH: (alvo == null ? 0 : alvo) - (def.z || 0) };
  };
  Vista3D.prototype.mostrarAnel = function (pt) {
    var T = G.THREE;
    if (!this.anel) {
      this.anel = new T.Mesh(new T.RingGeometry(0.92, 1, 40), new T.MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.8, depthTest: false, side: T.DoubleSide }));
      this.anel.rotation.x = -Math.PI / 2; this.anel.renderOrder = 999;
      this.s.add(this.anel);
    }
    var r = (this.pincel && this.pincel.raio) || 4;
    this.anel.scale.set(r, r, r);
    this.anel.position.set(pt.x, pt.y + 0.05, pt.z);
    this.anel.visible = true;
  };
  /** Aplica o pincel (elevar, abaixar, suavizar, achatar) nas alturas do terreno. */
  Vista3D.prototype.esculpir = function (dt) {
    var pc = this._pinc, pn = this.pincel;
    if (!pc || !pn) return;
    var tr = pc.tr, def = pc.def, res = Number(tr.resolucao) || 48, S2 = Number(tr.tamanho) || 60, L = res + 1, a = tr.alturas;
    if (!a || a.length !== L * L) return;
    var u = (pc.ponto.x - (def.x || 0) + S2 / 2) / S2 * res, v = (pc.ponto.z - (def.y || 0) + S2 / 2) / S2 * res;
    var rg = pn.raio / S2 * res, f = (pn.forca || 1) * dt * 4, max = (Number(tr.alturaMax) || 8) * 2;
    var x0 = Math.max(0, Math.floor(u - rg)), x1 = Math.min(res, Math.ceil(u + rg)), y0 = Math.max(0, Math.floor(v - rg)), y1 = Math.min(res, Math.ceil(v + rg));
    var copia = pn.modo === 'suavizar' ? a.slice() : null;
    for (var y = y0; y <= y1; y++) for (var x = x0; x <= x1; x++) {
      var d = Math.sqrt((x - u) * (x - u) + (y - v) * (y - v)) / Math.max(0.5, rg);
      if (d >= 1) continue;
      var w = (1 - d * d) * (1 - d * d), i = y * L + x, h = a[i] || 0;
      if (pn.modo === 'elevar') h += w * f;
      else if (pn.modo === 'abaixar') h -= w * f;
      else if (pn.modo === 'achatar') h += (pc.alvoH - h) * Math.min(1, w * f * 1.5);
      else if (pn.modo === 'suavizar') {
        var sm = 0, n = 0;
        for (var oy = -1; oy <= 1; oy++) for (var ox = -1; ox <= 1; ox++) { var xx = x + ox, yy = y + oy; if (xx < 0 || yy < 0 || xx > res || yy > res) continue; sm += copia[yy * L + xx]; n++; }
        h += (sm / n - h) * Math.min(1, w * f * 2);
      }
      a[i] = Math.round(Math.max(0, Math.min(max, h)) * 100) / 100;
    }
    Flow.d3.atualizarMalhaTerreno(pc.item.r.terreno, tr);
    pc.item.chave = JSON.stringify(def.componentes || []); // nao reconstruir a malha a cada quadro
    pc.mudou = true;
  };

  Vista3D.prototype.tocar = function (q) {
    var T = G.THREE;
    var m = new T.Vector2(q.x / this.cv.clientWidth * 2 - 1, -(q.y / this.cv.clientHeight) * 2 + 1);
    var ray = new T.Raycaster();
    ray.setFromCamera(m, this.cam);
    var hits = ray.intersectObjects(this.raiz.children, true);
    var id = null;
    for (var i = 0; i < hits.length; i++) { if (hits[i].object.userData.idFlow) { id = hits[i].object.userData.idFlow; break; } }
    if (this.op.aoTocar) this.op.aoTocar(id);
  };

  G.Vista3D = Vista3D;
})(this);
