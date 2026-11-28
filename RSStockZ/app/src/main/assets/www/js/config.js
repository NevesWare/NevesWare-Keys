/* ==========================================================================
   Configuração central do RS Stock.
   Para ativar contas na nuvem, preencha "supabase" e mude features.accounts.
   ========================================================================== */
window.RS = window.RS || {};
RS.screens = {};

RS.config = {
  appName: 'RS Stock',
  packageName: 'com.flowlabs.rsstockz',   // pacote Android (as atualizações são só deste pacote)
  version: '3.0.0',
  versionCode: 1,
  studio: 'FlowLabs Studio',
  year: new Date().getFullYear(),

  /* Site oficial — o botão aparece como "Em breve" enquanto estiver vazio. */
  siteUrl: '',

  /* Supabase (futuro): https://supabase.com → Project Settings → API */
  /* Supabase (projeto RSStock). A chave publicável é pública por natureza — a segurança
     fica nas regras RLS do banco. Nunca coloque aqui a chave service_role. */
  supabase: {
    url: 'https://yycbznbocdylbghutdrp.supabase.co',
    anonKey: 'sb_publishable_mZUjcoDsUf1CYahMdGtK5g_ZJjRXos3'
  },

  features: {
    accounts: true,    // login com nick/e-mail e cadastro com e-mail
    cloudSync: true,   // backup/sincronização na nuvem
    updates: true,     // verificação de atualização do app
    site: false        // botão "Visitar site"
  },

  categories: ['Alimentos', 'Bebidas', 'Laticínios', 'Carnes', 'Hortifruti', 'Padaria', 'Congelados', 'Limpeza', 'Higiene', 'Medicamentos', 'Cosméticos', 'Pet', 'Outros'],
  units: ['un', 'cx', 'pct', 'kg', 'g', 'L', 'ml'],

  /* Tema especial vermelho e branco (Coca) */
  cocaAccent: { name: 'Coca', a: '#e4000f', b: '#ff4b55', rgb: '228, 0, 15' },
  riosulAccent: { name: 'Rio Sul', a: '#0a4fa3', b: '#ffc20e', rgb: '10, 79, 163' },

  accents: {
    violet: { name: 'Violeta', a: '#7c5cff', b: '#4cc9ff', rgb: '124, 92, 255' },
    blue:   { name: 'Azul',    a: '#3b82f6', b: '#22d3ee', rgb: '59, 130, 246' },
    mint:   { name: 'Menta',   a: '#10b981', b: '#a3e635', rgb: '16, 185, 129' },
    pink:   { name: 'Rosa',    a: '#ec4899', b: '#a855f7', rgb: '236, 72, 153' },
    sunset: { name: 'Pôr do sol', a: '#f97316', b: '#f43f5e', rgb: '249, 115, 22' },
    ocean:  { name: 'Oceano',  a: '#06b6d4', b: '#6366f1', rgb: '6, 182, 212' }
  }
};

RS.logoSrc = () => { const t = RS.store && RS.store.settings && RS.store.settings.theme; return t === 'coca' ? 'img/logo-coca.png' : t === 'riosul' ? 'img/icon-riosul.png' : 'img/logo.png'; };
