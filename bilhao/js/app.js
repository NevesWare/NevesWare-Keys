'use strict';
/* Inicializacao */
(function boot() {
  applyPrefs();
  BG.init();
  document.addEventListener('contextmenu', function (e) { if (!e.target.closest('input')) e.preventDefault(); });
  document.addEventListener('gesturestart', function (e) { e.preventDefault(); });
  window.addEventListener('pagehide', function () { G.save(); });
  document.addEventListener('visibilitychange', function () { if (document.hidden) { G.save(); _bkT = 0; backupSoon(); } });
  screenIntro();
})();

/* Botao voltar do Android (chamado pelo app nativo): fecha o que estiver aberto. */
window.androidBack = function () {
  if (typeof PH !== 'undefined' && PH) { closePhone(); return true; }
  const s = $$('#layer .sheet-wrap').filter(function (w) { return !w._closed; });
  if (s.length) {
    const top = s[s.length - 1];
    if (!top.classList.contains('ev') && !top.classList.contains('coach')) closeSheet(top);
    return true;
  }
  if (CUR === 'game' && UI.view !== 'home') { setView('home'); return true; }
  return false;
};
