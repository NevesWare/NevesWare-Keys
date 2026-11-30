# OrçaPix by NevesWare 💚

**Orçamentos, recibos, ordens de serviço e pedidos em PDF, com QR Code Pix pro cliente pagar na hora.**
Sem cadastro, funciona offline, instala como app no celular.

## Por que isso vende

Existem milhões de MEIs e autônomos no Brasil (eletricista, diarista, manicure, designer, mecânico, confeiteira...).
A maioria ainda manda orçamento **por mensagem de texto no WhatsApp**. O OrçaPix deixa tudo profissional em 1 minuto:

- PDF bonito com a marca da pessoa
- **QR Code Pix com o valor já preenchido** (padrão oficial do Banco Central, testado)
- Botão "Enviar no WhatsApp" com o resumo e o Pix copia e cola
- Recibo com o valor por extenso ("trezentos e cinquenta reais")
- Histórico, duplicar orçamento, numeração automática

## Como você ganha dinheiro (modelo freemium)

| Grátis | Premium (R$ 9,90/mês · R$ 59,90/ano · R$ 97 vitalício) |
|---|---|
| Marca d'água "Feito com OrçaPix" | Sem marca d'água |
| Cor verde padrão | Logo + cor da marca |
| Até 5 documentos no histórico | Histórico ilimitado |
| Anúncio na página | Sem anúncios |

**O plano grátis faz marketing por você:** todo PDF e toda mensagem de WhatsApp enviada leva "Feito com OrçaPix" para o cliente do seu cliente.

O pagamento é por **Pix direto pra você** (sem taxa de gateway):
1. O usuário escolhe o plano e paga pelo QR Code gerado no app.
2. Ele clica em "Enviar comprovante" → abre seu WhatsApp.
3. Você abre o `admin.html`, gera a key e cola no `keys.json` aqui do repositório.
4. Manda a mensagem pronta pro cliente; ele cola a key e o Premium libera na hora.

## Colocar no ar (5 minutos, grátis)

1. **Edite o `CONFIG` no topo do `<script>` em `index.html`:**
   - `pixDono`: sua chave Pix
   - `pixNome` / `pixCidade`: seu nome e cidade (como no banco)
   - `whatsDono`: seu WhatsApp, ex.: `5511999999999`
   - preços dos planos, se quiser mudar
2. **Deixe o repositório público** (o app lê o `keys.json` pelo raw do GitHub). Se quiser manter este repo privado, crie um repo público só com o `keys.json` e troque o `keysUrl`.
3. **GitHub Pages:** Settings → Pages → Branch `main` / root → Save.
   Seu site fica em `https://nevesware.github.io/NevesWare-Keys/`.
4. (Opcional) Compre um domínio `.com.br` (~R$ 40/ano) e aponte pro Pages.
5. (Opcional) Coloque o código do **Google AdSense** no lugar do `<div id="adSlot">`.

## Arquivos

- `index.html`: o app inteiro
- `admin.html`: gerador de keys + mensagem pronta pro cliente (não divulgue o link)
- `keys.json`: licenças `{key, nome, vip, expira}`
- `qrcode.min.js`: gerador de QR (MIT, Kazuhiko Arase), embutido pra funcionar offline
- `sw.js` + `manifest.json` + `icon.svg`: app instalável / offline

## Plano de divulgação (o que mais dá resultado)

1. **Reels/TikTok "antes x depois":** orçamento no texto do WhatsApp vs. PDF com QR Pix. Gancho: *"Pare de perder cliente mandando orçamento assim"*.
2. **Grupos de Facebook e WhatsApp** de MEI, eletricistas, diaristas, confeiteiras, manicures: ofereça grátis e deixe a marca d'água trabalhar.
3. **Nichos com landing própria** (copie o `index.html` e troque o título): "Orçamento para eletricista", "Recibo de aluguel", "Orçamento de bolo"... Cada uma rankeia no Google para uma busca diferente.
4. **Indicação:** dê 1 mês grátis para quem trouxer 3 amigos pagantes.

Meta realista: 100 assinantes × R$ 9,90 = **~R$ 990/mês recorrente**, sem custo de servidor.

## Limitações honestas

- A checagem da key é feita no navegador: quem entende de programação consegue burlar. Para o público-alvo (MEI) isso quase nunca acontece. Se crescer, o próximo passo é validar a key num backend (ex.: Supabase) e automatizar o Pix com um gateway (Mercado Pago / Asaas) para liberar sem trabalho manual.
- O `keys.json` é público: guarde nele só o primeiro nome do cliente, nunca CPF/e-mail.
