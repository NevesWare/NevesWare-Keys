# Bilhão: E agora? — FlowLabs Studio

Simulador para celular: você acerta as 6 dezenas da Mega-Sena, ganha **R$ 1 bilhão** (valor editável) e decide o que fazer com o dinheiro.

Roda 100% offline (HTML + CSS + JS puro, sem bibliotecas externas). Cabe em uma tela só: não tem rolagem de página, só listas internas.

## Como abrir no FlowLabs Studio
1. Importe a pasta `bilhao/` (ou o `bilhao.zip`) em **Abrir > Importar zip** / **Abrir pasta do celular**.
2. O ponto de entrada é `index.html`. Use o modelo **Página web (HTML)**, se o Studio pedir.
3. Aperte ▶ para testar ou gere o APK.

## Estrutura
```
index.html        tela única (carrega os scripts)
css/style.css     visual escuro com vidro (glass) e efeitos 3D
js/icons.js       ícones SVG
js/data.js        catálogo: carros, motos, imóveis, moda, tecnologia, viagens, presentes, construções, cidades
js/engine.js      economia: banco, rendimentos, impostos, pessoas, cartório, terrenos, eventos, projeção
js/tree3d.js      árvore 3D (skill tree) com arrastar, pinça e zoom
js/ui.js          intro animada, login, cadastro, esqueci a senha, anônimo, sorteio
js/game.js        HUD, Início, Árvore de compras, Pessoas, Mapa 3D
js/phone.js       celular do jogo (Banco, Pix, Cartório, Shopping, Simulador, Mensagens, Garagem, Contatos) e Configurações
js/app.js         inicialização
flow.json         metadados do projeto
icon.png          ícone FlowLabs
```

## O que tem
- **Intro animada** FlowLabs Studio, © direitos reservados e versão.
- **Login / Cadastro / Esqueci a senha / Jogar como anônimo** (pede o nome). Contas ficam salvas no aparelho.
  Google, Discord e site: botões com selo "em breve".
- **Sorteio**: escolha 6 dezenas (ou Surpresinha), globo animado, confete e o prêmio contando.
- **Início**: patrimônio, renda passiva, gastos fixos, sobra mensal, gráfico com histórico e projeção (1, 5 ou 10 anos).
- **Árvore (skill tree 3D)**: Veículos (carros e motos por marca, náutica, aéreo), Imóveis, Casa & Lazer, Tecnologia, Moda, Experiências, Presentes/Caridade e **Personalizado**.
  Gastar e presentear sobe o **nível** e desbloqueia galhos (supercarros, jatos, ilha...). Preço de qualquer item é editável (lápis).
- **Garagem**: cada carro/moto ocupa 1 vaga. Casas dão vagas; garagens, galpões e museus de carros são construídos em terrenos.
- **Pessoas (árvore 3D)**: família, amigos e parentes dos amigos. Pix na hora, Pix mensal, presentes, contratar amigo (parceiro, segurança, motorista...) com salário mensal. Anel = felicidade.
- **Mapa 3D**: compre terreno (cidade + tamanho), construa casa, mansão, garagem, piscina, loja, mercado, posto, empresa, fábrica, hotel, prédio de aluguel, usina solar... Negócios dão lucro variável todo mês.
- **Celular**: Banco (conta, dinheiro na mão, poupança, CDB, Tesouro, ações, cripto), Pix, Cartório (doar com ITCMD ou colocar no nome de outra pessoa, com risco de multa), Shopping com busca, Simulador ("quanto posso gastar por mês sem diminuir o patrimônio?"), Mensagens e Garagem.
- **Tempo**: mês de 5 dias (editável), pausa / 1x / 2x / 4x e "Pular mês". No fim do mês: rendimentos, IR, IPVA/IPTU/manutenção, Pix mensais, salários e relatório.
- **Eventos**: parentes pedindo ajuda, golpe do Pix, primo distante, amigo querendo sócio.
- **Configurações**: qualidade gráfica (baixo/médio/alto), mostrar FPS, partículas, movimento 3D, som, vibração, dias por mês, segundos por dia, taxas de rendimento, ITCMD, novo jogo, sair.

Preços aproximados de mercado no Brasil, só para simulação.

© FlowLabs Studio. Todos os direitos reservados.
