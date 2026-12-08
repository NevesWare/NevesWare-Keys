'use strict';
/* Inicializacao */
(function boot() {
  applyPrefs();
  BG.init();
  document.addEventListener('contextmenu', function (e) { if (!e.target.closest('input')) e.preventDefault(); });
  document.addEventListener('gesturestart', function (e) { e.preventDefault(); });
  window.addEventListener('pagehide', function () { G.save(); });
  screenIntro();
})();
