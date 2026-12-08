'use strict';
/* Catalogo do jogo. Precos aproximados de mercado no Brasil (R$), so para simulacao.
   Todos podem ser editados dentro do jogo (lapis no item). */

const KINDS = {
  carro:     { label: 'Carro', vehicle: 1, reg: 1, dep: -0.010, cost: 0.0045, icon: 'car' },
  moto:      { label: 'Moto', vehicle: 1, reg: 1, dep: -0.012, cost: 0.0035, icon: 'moto' },
  barco:     { label: 'Náutica', reg: 1, dep: -0.008, cost: 0.009, icon: 'boat' },
  aero:      { label: 'Aeronave', reg: 1, dep: -0.006, cost: 0.011, icon: 'plane' },
  imovel:    { label: 'Imóvel', reg: 1, dep: 0.004, cost: 0.0012, icon: 'home' },
  casaextra: { label: 'Casa & Lazer', dep: -0.002, cost: 0.002, needsHouse: 1, icon: 'pool' },
  tech:      { label: 'Tecnologia', dep: -0.03, cost: 0, icon: 'gamepad' },
  moda:      { label: 'Moda', dep: -0.02, cost: 0, icon: 'shirt' },
  luxo:      { label: 'Relógios & Joias', dep: 0.003, cost: 0, icon: 'watch' },
  exp:       { label: 'Experiência', consumable: 1, icon: 'globe' },
  presente:  { label: 'Presente', consumable: 1, giftOnly: 1, icon: 'gift' },
  caridade:  { label: 'Doação', consumable: 1, charity: 1, icon: 'heart' },
  hobby:     { label: 'Hobbies & Pets', dep: -0.008, cost: 0.004, icon: 'paw' },
  custom:    { label: 'Personalizado', dep: 0, cost: 0, icon: 'sparkle' },
};

/* Niveis de status: gastar e presentear desbloqueia galhos da arvore */
const LEVELS = [
  { n: 'Recém-milionário', min: 0 },
  { n: 'Emergente', min: 1e6 },
  { n: 'Milionário de verdade', min: 10e6 },
  { n: 'Magnata', min: 50e6 },
  { n: 'Lenda', min: 200e6 },
];

const k = 1e3, M = 1e6;

const CARS = {
  'Fiat': { m: [['Uno Way (seminovo)', 45*k], ['Grand Siena', 82*k], ['Doblò', 105*k], ['Fiorino', 95*k], ['Ducato', 230*k], ['Mobi', 78*k], ['Argo', 98*k], ['Cronos', 108*k], ['Pulse', 118*k], ['Fastback Abarth', 160*k], ['Strada', 112*k], ['Toro', 165*k], ['Titano', 255*k], ['500e', 215*k]] },
  'Volkswagen': { m: [['Gol (seminovo)', 52*k], ['Up! TSI (seminovo)', 58*k], ['Fusca 1974 restaurado', 75*k], ['Kombi 1975 restaurada', 120*k], ['Golf GTI', 260*k], ['ID. Buzz', 450*k], ['Polo', 98*k], ['Virtus', 125*k], ['Nivus', 138*k], ['T-Cross', 155*k], ['Tera', 112*k], ['Taos', 205*k], ['Saveiro', 102*k], ['Amarok V6', 295*k], ['Jetta GLI', 235*k], ['ID.4', 300*k]] },
  'Chevrolet': { m: [['Opala 1979 restaurado', 140*k], ['Camaro SS', 450*k], ['Blazer EV', 480*k], ['Tahoe', 650*k], ['Onix', 96*k], ['Onix Plus', 108*k], ['Tracker', 135*k], ['Spin', 122*k], ['Montana', 128*k], ['S10 High Country', 290*k], ['Trailblazer', 300*k], ['Equinox EV', 330*k], ['Silverado', 520*k], ['Corvette Z06', 1.4*M]] },
  'Toyota': { m: [['Etios (seminovo)', 55*k], ['Prius', 230*k], ['Supra GR', 520*k], ['Bandeirante 1990', 160*k], ['Yaris', 112*k], ['Corolla', 165*k], ['Corolla Cross', 185*k], ['Hilux SRX', 320*k], ['SW4 Diamond', 410*k], ['RAV4 Híbrido', 340*k], ['Camry', 335*k], ['GR Corolla', 420*k], ['Land Cruiser 300', 950*k]] },
  'Honda': { m: [['Fit (seminovo)', 75*k], ['Civic Si (seminovo)', 150*k], ['NSX', 1.8*M], ['City Hatch', 122*k], ['City Sedan', 128*k], ['WR-V', 140*k], ['HR-V', 165*k], ['ZR-V', 225*k], ['Civic Híbrido', 265*k], ['Civic Type R', 430*k], ['CR-V', 330*k], ['Accord', 300*k]] },
  'Hyundai': { m: [['Kona Híbrido', 200*k], ['Ioniq 6', 380*k], ['Palisade', 450*k], ['HB20', 92*k], ['HB20S', 106*k], ['Creta', 145*k], ['Creta N Line', 175*k], ['Tucson', 230*k], ['Santa Fe', 360*k], ['Ioniq 5', 345*k]] },
  'Renault': { m: [['Kwid', 76*k], ['Kardian', 118*k], ['Duster', 128*k], ['Oroch', 148*k], ['Boreal', 180*k], ['Megane E-Tech', 280*k]] },
  'Nissan': { m: [['Versa', 115*k], ['Kicks', 150*k], ['Sentra', 180*k], ['Frontier', 290*k], ['Leaf', 240*k]] },
  'Jeep': { m: [['Gladiator', 520*k], ['Wagoneer S', 600*k], ['Renegade', 142*k], ['Compass', 205*k], ['Commander', 260*k], ['Grand Cherokee 4xe', 520*k], ['Wrangler Rubicon', 480*k]] },
  'Mitsubishi': { m: [['L200 Triton', 275*k], ['Triton Savana', 290*k], ['Eclipse Cross', 205*k], ['Pajero Sport', 340*k], ['Outlander', 310*k], ['ASX', 160*k]] },
  'Ford': { m: [['Ka (seminovo)', 48*k], ['EcoSport (seminovo)', 75*k], ['Bronco Raptor', 780*k], ['GT', 7.5*M], ['Territory', 225*k], ['Bronco Sport', 285*k], ['Maverick Híbrida', 250*k], ['Ranger XLT', 285*k], ['Ranger Raptor', 455*k], ['F-150 Lariat', 520*k], ['Mustang GT', 540*k], ['Mustang Mach-E', 490*k]] },
  'BYD': { m: [['Seagull', 99*k], ['Shark (picape híbrida)', 380*k], ['Yangwang U8', 1.6*M], ['Denza D9', 520*k], ['Dolphin Mini', 120*k], ['Dolphin', 150*k], ['King', 180*k], ['Song Pro', 200*k], ['Song Plus', 240*k], ['Seal', 300*k], ['Tan', 530*k], ['Han', 560*k]] },
  'GWM': { m: [['Ora 03', 150*k], ['Haval H6', 225*k], ['Haval H6 GT', 300*k], ['Tank 300', 360*k], ['Poer', 270*k]] },
  'Caoa Chery': { m: [['Tiggo 5x', 145*k], ['Tiggo 7', 175*k], ['Tiggo 8', 215*k], ['iCar', 120*k]] },
  'Peugeot': { m: [['208', 102*k], ['2008', 142*k], ['3008', 250*k], ['e-208', 180*k]] },
  'Citroën': { m: [['C3', 86*k], ['Basalt', 112*k], ['C3 Aircross', 125*k]] },
  'RAM': { m: [['Rampage', 255*k], ['1500 Rebel', 520*k], ['2500 Laramie', 480*k], ['3500', 520*k]] },
  'Kia': { m: [['Sportage', 230*k], ['Niro', 220*k], ['EV9', 700*k], ['Carnival', 400*k]] },
  'Volvo': { m: [['EX30', 235*k], ['XC40', 310*k], ['XC60', 390*k], ['XC90', 570*k]] },
  'BMW': { m: [['iX', 690*k], ['Z4 M40i', 560*k], ['M4 CSL', 1.3*M], ['XM', 1.4*M], ['320i', 335*k], ['X1', 310*k], ['X3', 460*k], ['X5', 720*k], ['M2', 700*k], ['M3 Competition', 820*k], ['X6 M', 1.2*M], ['M5', 1.1*M], ['i7', 1.35*M]] },
  'Mercedes-Benz': { m: [['CLA', 330*k], ['Sprinter (motorhome)', 900*k], ['EQS SUV', 980*k], ['AMG SL 63', 1.6*M], ['AMG One', 25*M], ['A 200', 300*k], ['C 300', 410*k], ['GLA', 340*k], ['GLC', 460*k], ['E 300', 610*k], ['S 500', 1.25*M], ['AMG GT 63', 1.55*M], ['G 63 AMG', 2.2*M], ['Maybach S 680', 3.6*M]] },
  'Audi': { m: [['A3 Sedan', 280*k], ['Q3', 300*k], ['Q5', 420*k], ['RS 3', 560*k], ['RS Q8', 1.3*M], ['RS 6 Avant', 1.15*M], ['RS e-tron GT', 1.2*M]] },
  'Porsche': { m: [['718 Cayman GT4 RS', 1.3*M], ['Taycan Turbo GT', 2*M], ['918 Spyder', 15*M], ['Macan', 620*k], ['Cayenne', 820*k], ['Panamera', 1*M], ['Taycan', 800*k], ['911 Carrera', 1.05*M], ['911 Turbo S', 2.1*M], ['911 GT3 RS', 2.6*M]] },
  'Land Rover': { m: [['Range Rover Evoque', 410*k], ['Discovery', 650*k], ['Defender 110', 720*k], ['Range Rover Sport', 950*k], ['Range Rover', 1.7*M]] },
  'Lexus': { m: [['UX', 300*k], ['NX', 420*k], ['RX', 560*k], ['LX', 1.1*M]] },
  'Maserati': { lvl: 1, m: [['Grecale', 720*k], ['Levante', 1*M], ['MC20', 2.6*M]] },
  'Aston Martin': { lvl: 1, m: [['Vantage', 2.2*M], ['DBX 707', 2.5*M], ['DB12', 2.9*M]] },
  'Bentley': { lvl: 1, m: [['Bentayga', 3.4*M], ['Continental GT', 4*M], ['Flying Spur', 3.8*M]] },
  'McLaren': { lvl: 1, m: [['GTS', 2.8*M], ['Artura', 3.2*M], ['750S', 4.5*M]] },
  'Ferrari': { lvl: 1, m: [['F8 Tributo (seminova)', 3.5*M], ['Daytona SP3', 25*M], ['LaFerrari', 35*M], ['Roma Spider', 3.2*M], ['296 GTB', 4*M], ['12Cilindri', 6.5*M], ['SF90 Stradale', 6*M], ['Purosangue', 7*M]] },
  'Lamborghini': { lvl: 1, m: [['Countach LPI 800-4', 22*M], ['Miura 1969', 18*M], ['Urus SE', 3.6*M], ['Huracán STO', 4.5*M], ['Temerario', 5*M], ['Revuelto', 6.5*M]] },
  'Rolls-Royce': { lvl: 2, m: [['Ghost', 5*M], ['Cullinan', 6.2*M], ['Spectre', 6.5*M], ['Phantom', 8*M]] },
  'Tesla': { m: [['Model 3', 380*k], ['Model Y', 420*k], ['Model S Plaid', 850*k], ['Model X Plaid', 950*k], ['Cybertruck', 1.1*M]] },
  'Mini': { m: [['Cooper S', 290*k], ['Countryman', 320*k], ['John Cooper Works', 360*k]] },
  'Jaguar': { m: [['F-Pace', 600*k], ['F-Type R', 900*k]] },
  'Alfa Romeo': { m: [['Tonale', 330*k], ['Giulia Quadrifoglio', 900*k]] },
  'Cadillac': { m: [['Lyriq', 700*k], ['Escalade', 1.2*M]] },
  'Zeekr': { m: [['X', 260*k], ['001', 420*k]] },
  'Omoda & Jaecoo': { m: [['Omoda 5', 160*k], ['Jaecoo 7', 190*k]] },
  'Lotus': { lvl: 1, m: [['Emira', 1.3*M], ['Eletre', 1.8*M], ['Evija', 15*M]] },
  'Rimac': { lvl: 3, m: [['Nevera', 16*M]] },
  'Bugatti': { lvl: 3, m: [['Chiron Super Sport', 28*M], ['Tourbillon', 42*M]] },
  'Koenigsegg': { lvl: 3, m: [['Gemera', 20*M], ['Jesko Absolut', 25*M]] },
  'Pagani': { lvl: 3, m: [['Utopia', 30*M]] },
};

const MOTOS = {
  'Honda': { m: [['Pop 110i', 10*k], ['Biz 125', 15*k], ['CG 160 Start', 16*k], ['CG 160 Fan', 18*k], ['CG 160 Titan', 20*k], ['Elite 125', 15*k], ['PCX 160', 22*k], ['ADV 160', 26*k], ['NXR 160 Bros', 22*k], ['XRE 190', 25*k], ['XRE 300 Sahara', 34*k], ['CB 300F Twister', 25*k], ['CB 500F', 42*k], ['CB 650R', 58*k], ['NC 750X', 62*k], ['CBR 650R', 62*k], ['Africa Twin', 105*k], ['CBR 1000RR-R Fireblade', 170*k], ['Gold Wing', 235*k]] },
  'Yamaha': { m: [['Neo 125', 14*k], ['Factor 150', 17*k], ['Fazer FZ15', 19*k], ['Crosser 150', 22*k], ['NMax 160', 23*k], ['Fazer FZ25', 25*k], ['Lander 250', 28*k], ['XMax 250', 33*k], ['MT-03', 37*k], ['R3', 38*k], ['MT-07', 56*k], ['Ténéré 700', 72*k], ['MT-09', 72*k], ['Tracer 9 GT', 85*k], ['R1', 145*k]] },
  'Suzuki': { m: [['Burgman 125', 16*k], ['V-Strom 650', 62*k], ['GSX-8S', 60*k], ['GSX-S1000', 78*k], ['Hayabusa', 145*k]] },
  'Kawasaki': { m: [['Ninja 500', 38*k], ['Z650', 50*k], ['Versys 650', 58*k], ['Z900', 66*k], ['Ninja ZX-6R', 78*k], ['Ninja ZX-10R', 125*k], ['Ninja H2', 320*k]] },
  'BMW Motorrad': { m: [['G 310 GS', 33*k], ['F 900 R', 72*k], ['F 900 GS', 85*k], ['R 1300 GS', 135*k], ['S 1000 RR', 145*k], ['M 1000 RR', 260*k]] },
  'Triumph': { m: [['Speed 400', 30*k], ['Trident 660', 50*k], ['Tiger 900', 82*k], ['Street Triple 765 RS', 88*k], ['Speed Triple 1200 RS', 115*k], ['Rocket 3', 155*k]] },
  'Ducati': { m: [['Scrambler Icon', 62*k], ['Monster', 78*k], ['Multistrada V4 S', 155*k], ['Diavel V4', 165*k], ['Streetfighter V4 S', 175*k], ['Panigale V4 S', 210*k]] },
  'Harley-Davidson': { m: [['X 350', 32*k], ['Nightster', 82*k], ['Fat Boy', 125*k], ['Street Glide', 165*k], ['Road Glide', 175*k], ['CVO Road Glide', 310*k]] },
  'Royal Enfield': { m: [['Hunter 350', 21*k], ['Classic 350', 25*k], ['Meteor 350', 25*k], ['Himalayan 450', 31*k], ['Interceptor 650', 35*k], ['Super Meteor 650', 40*k]] },
  'KTM': { m: [['390 Duke', 36*k], ['390 Adventure', 42*k], ['890 Duke R', 80*k], ['1390 Super Duke R', 135*k]] },
  'Shineray': { m: [['Jet 50', 8*k], ['Worker 125', 11*k], ['Rio 125', 12*k]] },
  'Haojue': { m: [['DK 150', 14*k], ['Master Ride 150', 15*k], ['NK 150', 16*k]] },
  'Vespa': { m: [['Primavera 150', 30*k], ['GTS 300', 48*k]] },
  'Indian': { m: [['Scout Bobber', 95*k], ['Chieftain', 160*k]] },
  'MV Agusta': { m: [['Brutale 800', 110*k], ['Rush 1000', 260*k]] },
  'Voltz': { m: [['EV1 Sport', 15*k], ['EVS', 22*k]] },
};

/* Listas simples: [nome, preco, extra] */
const LISTS = {
  nautica: { kind: 'barco', items: [['Jet ski Sea-Doo', 130*k], ['Lancha Focker 242', 900*k], ['Veleiro 40 pés', 1.5*M], ['Lancha Schaefer 400', 4*M], ['Iate Azimut 60', 22*M, { lvl: 1 }], ['Iate Ferretti 720', 35*M, { lvl: 2 }], ['Mega iate 50 m', 300*M, { lvl: 3 }]] },
  aereo: { kind: 'aero', items: [['Paramotor', 60*k], ['Cirrus SR22', 6*M], ['Helicóptero Robinson R44', 4*M], ['Helicóptero Airbus H125', 15*M, { lvl: 1 }], ['Embraer Phenom 100', 30*M, { lvl: 2 }], ['Embraer Phenom 300E', 70*M, { lvl: 2 }], ['Embraer Praetor 600', 150*M, { lvl: 3 }], ['Gulfstream G700', 450*M, { lvl: 4 }]] },
  casas: { kind: 'imovel', items: [['Casa popular (interior SP)', 280*k, { vagas: 1 }], ['Casa térrea (Campinas)', 650*k, { vagas: 2 }], ['Sobrado (Curitiba)', 1.1*M, { vagas: 3 }], ['Casa em condomínio (Goiânia)', 2.2*M, { vagas: 4 }], ['Casa de praia (Ubatuba)', 3.5*M, { vagas: 3 }], ['Casa no Lago Sul (Brasília)', 9*M, { vagas: 6 }], ['Mansão no Morumbi (SP)', 18*M, { vagas: 8, lvl: 1 }], ['Mansão em Alphaville', 25*M, { vagas: 10, lvl: 1 }], ['Mansão na Barra (RJ)', 30*M, { vagas: 10, lvl: 1 }], ['Mansão em Jurerê (Floripa)', 35*M, { vagas: 8, lvl: 2 }]] },
  aptos: { kind: 'imovel', items: [['Kitnet (centro SP)', 220*k, { vagas: 0 }], ['Apê 2 quartos (BH)', 450*k, { vagas: 1 }], ['Apê 3 quartos (Porto Alegre)', 900*k, { vagas: 2 }], ['Apê alto padrão (Itaim Bibi)', 4.5*M, { vagas: 3 }], ['Apê em Miami', 15*M, { vagas: 2, lvl: 1 }], ['Cobertura no Leblon (RJ)', 25*M, { vagas: 4, lvl: 1 }], ['Cobertura duplex (Balneário Camboriú)', 40*M, { vagas: 5, lvl: 2 }]] },
  rural: { kind: 'imovel', items: [['Chácara (Atibaia)', 1.5*M, { vagas: 4 }], ['Sítio (Sul de Minas)', 2.5*M, { vagas: 5 }], ['Casa em Orlando (EUA)', 5*M, { vagas: 3 }], ['Quinta em Portugal', 25*M, { vagas: 6, lvl: 1 }], ['Fazenda de café (MG)', 35*M, { vagas: 12, lvl: 2 }], ['Fazenda de gado (MT)', 60*M, { vagas: 20, lvl: 2 }], ['Ilha particular (Angra)', 120*M, { vagas: 6, lvl: 3 }]] },
  pets: { kind: 'hobby', items: [['Golden Retriever com pedigree', 6*k], ['Bulldog Francês', 8*k], ['Spitz Alemão', 9*k], ['Gato Maine Coon', 7*k], ['Papagaio legalizado', 6*k], ['Aquário marinho completo', 40*k], ['Cavalo Mangalarga', 80*k], ['Cavalo Quarto de Milha campeão', 600*k, { lvl: 1 }], ['Haras completo', 12*M, { lvl: 2 }]] },
  esportes: { kind: 'hobby', items: [['Bike speed Specialized', 25*k], ['Bike elétrica', 18*k], ['Prancha de surf custom', 4*k], ['Kit de golfe Titleist', 15*k], ['Kart profissional', 45*k], ['Equipamento de mergulho', 20*k], ['Kit de pesca esportiva', 12*k], ['Drone DJI Mavic', 15*k], ['Mesa de sinuca oficial', 30*k], ['Simulador de corrida', 80*k], ['Paraquedismo (curso AFF)', 18*k]] },
  colecao: { kind: 'luxo', items: [['Camisa autografada do Pelé', 90*k], ['Coleção de tênis raros', 250*k], ['Cartas Pokémon raras', 120*k], ['Quadro de artista brasileiro', 300*k], ['Escultura de bronze', 450*k], ['Obra de Tarsila (réplica museu)', 1*M], ['Quadro de Romero Britto', 600*k], ['Obra de Portinari', 8*M, { lvl: 1 }], ['Quadro de Picasso', 120*M, { lvl: 3 }]] },
  eletro: { kind: 'casaextra', items: [['Geladeira inverse premium', 25*k], ['Cozinha planejada', 120*k], ['Móveis planejados (casa toda)', 300*k], ['Ar-condicionado em todos os cômodos', 60*k], ['Cama king com colchão premium', 40*k], ['Sofá de couro italiano', 70*k], ['Lustre de cristal', 90*k], ['Sala de cinema privada', 900*k], ['Elevador residencial', 250*k], ['Gerador de energia', 150*k]] },
  piscinas: { kind: 'casaextra', items: [['Piscina simples', 60*k], ['Piscina aquecida', 150*k], ['Hidromassagem / Spa', 80*k], ['Piscina borda infinita', 600*k]] },
  conforto: { kind: 'casaextra', items: [['Churrasqueira gourmet', 90*k], ['Energia solar', 80*k], ['Automação residencial', 120*k], ['Academia em casa', 120*k], ['Adega climatizada', 150*k], ['Home theater', 250*k], ['Quadra de tenis', 400*k], ['Heliponto', 900*k, { lvl: 1 }]] },
  games: { kind: 'tech', items: [['Nintendo Switch 2', 4.5*k], ['Xbox Series S', 3*k], ['PlayStation 5 Slim', 4*k], ['Xbox Series X', 5*k], ['PlayStation 5 Pro', 7*k], ['Steam Deck OLED', 5.5*k], ['Meta Quest 3', 4.3*k], ['Cadeira gamer', 2.5*k], ['PC Gamer RTX 5090', 45*k], ['Setup gamer completo', 80*k]] },
  celulares: { kind: 'tech', items: [['Motorola Edge', 3.5*k], ['iPhone 17', 8*k], ['Xiaomi 15 Ultra', 9*k], ['Galaxy S25 Ultra', 10*k], ['iPhone 17 Pro Max', 13*k], ['Galaxy Z Fold7', 14*k]] },
  pcs: { kind: 'tech', items: [['MacBook Air', 12*k], ['iPad Pro', 15*k], ['Notebook gamer', 20*k], ['MacBook Pro M5 Max', 35*k], ['Apple Vision Pro', 40*k]] },
  tvs: { kind: 'tech', items: [['AirPods Pro', 2.5*k], ['Caixa JBL Boombox', 3.5*k], ['Soundbar Dolby Atmos', 8*k], ['Smart TV 85" 4K', 15*k], ['Paredão de som', 60*k], ['TV OLED 97"', 150*k]] },
  perfumes: { kind: 'moda', items: [['Kit de perfumes nacionais', 1.5*k], ['Dior Sauvage', 1.2*k], ['Chanel N°5', 1.6*k], ['Tom Ford Oud Wood', 3*k], ['Creed Aventus', 4*k], ['Coleção Maison Francis Kurkdjian', 15*k]] },
  roupas: { kind: 'moda', items: [['Camisa oficial do time', 700], ['Polo Lacoste', 800], ['Óculos Ray-Ban', 1.2*k], ['Kit Nike / Adidas', 3*k], ['Óculos Prada', 3.5*k], ['Guarda-roupa novo', 5*k], ['Moletom Balenciaga', 9*k], ['Terno sob medida', 15*k], ['Jaqueta Gucci', 25*k], ['Vestido de grife', 40*k]] },
  tenis: { kind: 'moda', items: [['Nike Dunk', 1.2*k], ['Air Jordan 1', 1.8*k], ['New Balance 990', 2*k], ['Yeezy 350', 3*k], ['Balenciaga Triple S', 9*k], ['Louis Vuitton Trainer', 12*k]] },
  bolsas: { kind: 'moda', items: [['Prada Re-Edition', 15*k], ['Louis Vuitton Neverfull', 18*k], ['Gucci Marmont', 20*k], ['Chanel Classic Flap', 75*k], ['Hermès Birkin', 300*k]] },
  relogios: { kind: 'luxo', items: [['Casio G-Shock', 1.2*k], ['Apple Watch Ultra 3', 9*k], ['Tag Heuer Carrera', 40*k], ['Omega Speedmaster', 60*k], ['Rolex Submariner', 110*k], ['Rolex Daytona', 300*k], ['Audemars Piguet Royal Oak', 700*k], ['Patek Philippe Nautilus', 1.5*M, { lvl: 1 }], ['Richard Mille RM 011', 3.5*M, { lvl: 2 }]] },
  joias: { kind: 'luxo', items: [['Colar Tiffany', 30*k], ['Corrente de ouro 18k', 40*k], ['Brinco de diamante', 50*k], ['Pulseira Cartier Love', 60*k], ['Anel de diamante 1ct', 80*k]] },
  passeios: { kind: 'exp', items: [['Rodízio de churrasco pra família toda', 3*k], ['Final de semana em Campos do Jordão', 8*k], ['Jantar no restaurante do Fasano', 6*k], ['Dia de spa', 5*k], ['Show particular de pagode', 150*k], ['Camarote no Carnaval da Sapucaí', 60*k], ['Jogo da Seleção (camarote)', 40*k], ['Voo de balão na Capadócia', 25*k], ['Passeio de helicóptero no Rio', 6*k]] },
  viagens: { kind: 'exp', items: [['Fernando de Noronha', 50*k], ['Disney com a família', 120*k], ['Japão 20 dias', 150*k], ['Europa 30 dias', 180*k], ['Maldivas', 200*k], ['Dubai de luxo', 250*k], ['Cruzeiro de luxo', 300*k], ['Volta ao mundo', 1*M], ['Viagem ao espaço', 3.5*M, { lvl: 2 }]] },
  eventos: { kind: 'exp', items: [['Rock in Rio VIP', 15*k], ['Show no camarote', 20*k], ['Fórmula 1 (Paddock)', 80*k], ['Copa do Mundo (pacote)', 120*k], ['Super Bowl', 150*k], ['Festa de aniversário épica', 500*k], ['Casamento dos sonhos', 2*M]] },
  presentes: { kind: 'presente', items: [['Buquê de flores', 400], ['Cesta de café premium', 800], ['Festa surpresa', 30*k], ['Quitar as dívidas', 100*k], ['Viagem dos sonhos', 100*k], ['Cirurgia / tratamento', 200*k], ['Reforma da casa', 250*k], ['Pagar a faculdade', 300*k], ['Plano de saúde vitalício', 500*k], ['Abrir um negócio pra ele(a)', 500*k]] },
  caridade: { kind: 'caridade', items: [['Poço artesiano no sertão', 80*k], ['Cestas básicas (1000 famílias)', 150*k], ['ONG de animais', 200*k], ['Doacao Teleton', 500*k], ['Hospital do câncer', 1*M], ['Bolsas de estudo (50 alunos)', 2*M], ['Construir uma escola', 5*M]] },
};

/* Construcoes no terreno */
const BUILD = {
  casa:      { n: 'Casa', icon: 'home', area: 250, cost: 900*k, days: 6, vagas: 2, h: 26, c: '#e9e4da' },
  mansao:    { n: 'Mansão', icon: 'crown', area: 1200, cost: 7*M, days: 12, vagas: 8, h: 34, c: '#f4efe6' },
  garagem:   { n: 'Garagem (6 vagas)', icon: 'garage', area: 150, cost: 180*k, days: 3, vagas: 6, h: 14, c: '#9aa3b5' },
  galpao:    { n: 'Galpão-garagem (30 vagas)', icon: 'garage', area: 800, cost: 1.2*M, days: 6, vagas: 30, h: 20, c: '#8b93a6' },
  museu:     { n: 'Museu de carros (100 vagas)', icon: 'car', area: 3000, cost: 6*M, days: 10, vagas: 100, h: 24, c: '#c7ccd9' },
  piscina:   { n: 'Piscina', icon: 'pool', area: 120, cost: 150*k, days: 3, h: 2, c: '#5ec8ff', pool: 1 },
  heliponto: { n: 'Heliponto', icon: 'heli', area: 400, cost: 1*M, days: 4, h: 3, c: '#4a5060' },
  lavajato:  { n: 'Lava-jato', icon: 'car', area: 300, cost: 350*k, days: 3, inc: 9*k, h: 12, c: '#7cc4ff' },
  loja:      { n: 'Loja', icon: 'store', area: 200, cost: 600*k, days: 5, inc: 14*k, h: 16, c: '#ff9ec7' },
  restaurante:{ n: 'Restaurante', icon: 'store', area: 350, cost: 1.2*M, days: 6, inc: 30*k, h: 16, c: '#ffb36b' },
  academia:  { n: 'Academia', icon: 'dumbbell', area: 700, cost: 2*M, days: 7, inc: 42*k, h: 20, c: '#a6f0c6' },
  mercado:   { n: 'Mercado', icon: 'cart', area: 1200, cost: 4*M, days: 8, inc: 85*k, h: 18, c: '#ffd76b' },
  posto:     { n: 'Posto de combustível', icon: 'fuel', area: 1500, cost: 4.5*M, days: 8, inc: 95*k, h: 14, c: '#ff8f6b' },
  empresa:   { n: 'Empresa (escritório)', icon: 'briefcase', area: 1000, cost: 8*M, days: 10, inc: 180*k, h: 60, c: '#9fd0ff' },
  predio:    { n: 'Prédio p/ aluguel', icon: 'building', area: 1000, cost: 18*M, days: 15, inc: 130*k, h: 80, c: '#d6dcef' },
  fabrica:   { n: 'Fábrica', icon: 'factory', area: 6000, cost: 30*M, days: 18, inc: 650*k, h: 30, c: '#b9a6ff' },
  logistica: { n: 'Centro logístico', icon: 'layers', area: 15000, cost: 25*M, days: 15, inc: 420*k, h: 22, c: '#a0a8ba' },
  hotel:     { n: 'Hotel', icon: 'hotel', area: 4000, cost: 45*M, days: 20, inc: 900*k, h: 90, c: '#ffe2a8' },
  usina:     { n: 'Usina solar', icon: 'sun', area: 20000, cost: 12*M, days: 12, inc: 200*k, h: 4, c: '#2b3550' },
};

/* Cidades (preco do m2 do terreno) */
const CITIES = [
  { n: 'São Paulo', m2: 4500 }, { n: 'Rio de Janeiro', m2: 4000 }, { n: 'Balneário Camboriú', m2: 8000 },
  { n: 'Florianópolis', m2: 3500 }, { n: 'Brasília', m2: 3000 }, { n: 'Curitiba', m2: 2200 },
  { n: 'Campinas', m2: 1800 }, { n: 'Belo Horizonte', m2: 2000 }, { n: 'Goiânia', m2: 1200 },
  { n: 'Interior', m2: 400 }, { n: 'Zona rural', m2: 25 },
  { n: 'Búzios', m2: 5000 }, { n: 'Angra dos Reis', m2: 3200 }, { n: 'Litoral Norte (SP)', m2: 3800 }, { n: 'Campos do Jordão', m2: 2600 }, { n: 'Gramado', m2: 2800 }, { n: 'Lago de Furnas', m2: 900 },
];
const LAND_SIZES = [250, 500, 1000, 2500, 5000, 20000, 100000];

/* Relacoes para adicionar pessoas */
const RELS_FAM = ['Mãe', 'Pai', 'Irmã', 'Irmão', 'Filha', 'Filho', 'Esposa', 'Marido', 'Namorada', 'Namorado', 'Avó', 'Avô', 'Tia', 'Tio', 'Prima', 'Primo', 'Sobrinha', 'Sobrinho', 'Sogra', 'Sogro', 'Madrinha', 'Padrinho', 'Cunhada', 'Cunhado', 'Neta', 'Neto', 'Bisavó', 'Bisavô', 'Madrasta', 'Padrasto', 'Afilhada', 'Afilhado'];
const RELS_FRIEND = ['Amigo', 'Amiga', 'Melhor amigo', 'Melhor amiga', 'Colega', 'Vizinho', 'Vizinha'];
const RELS_FRIEND_FAM = ['Mãe', 'Pai', 'Irmã', 'Irmão', 'Filha', 'Filho', 'Esposa', 'Marido', 'Avó', 'Tia', 'Tio'];
const ROLES = [
  { n: 'Parceiro (anda contigo)', s: 8*k },
  { n: 'Segurança', s: 12*k },
  { n: 'Motorista', s: 7*k },
  { n: 'Assessor pessoal', s: 15*k },
  { n: 'Personal trainer', s: 6*k },
  { n: 'Gerente dos negocios', s: 25*k },
];

/* Investimentos */
const INV = {
  poup:    { n: 'Poupança', ir: 0, vol: 0, c: '#6ee7a8', d: 'Isenta de IR. Rende pouco, mas é segura.' },
  cdb:     { n: 'CDB 100% CDI', ir: 0.15, vol: 0, c: '#7cc4ff', d: 'Renda fixa. IR de 15% sobre o rendimento.' },
  tesouro: { n: 'Tesouro Selic', ir: 0.15, vol: 0, c: '#ffc94d', d: 'Título do governo. Muito seguro.' },
  acoes:   { n: 'Ações (Ibovespa)', ir: 0.15, vol: 4, c: '#a78bfa', d: 'Rende mais na média, mas oscila todo mês.' },
  cripto:  { n: 'Cripto (Bitcoin)', ir: 0.15, vol: 12, c: '#ffa45c', d: 'Montanha-russa: pode dobrar ou derreter.' },
};

/* assinaturas de sites e servicos (nomes ficticios, precos aproximados) -- pagas no Pix automatico */
const SUB_CATS = { video: 'Filmes e séries', musica: 'Música', jogos: 'Jogos', apps: 'Apps e nuvem', vida: 'Vida e saúde', luxo: 'Luxo e exclusivos' };
const SUBS = {
  flix:     { n: 'FlixMax', d: 'Filmes e séries em 4K', p: 59.9, cat: 'video', c: '#e50914', i: 'play' },
  maxi:     { n: 'Maxi+', d: 'Séries premiadas e esportes', p: 49.9, cat: 'video', c: '#3b5bff', i: 'play' },
  animu:    { n: 'Animu', d: 'Animes sem anúncio', p: 29.9, cat: 'video', c: '#ff8a3d', i: 'play' },
  esporte:  { n: 'Arena Sports', d: 'Futebol ao vivo, todos os jogos', p: 99.9, cat: 'video', c: '#16c784', i: 'trophy' },
  sonora:   { n: 'Sonora Music', d: 'Músicas e podcasts sem anúncio', p: 21.9, cat: 'musica', c: '#1ed760', i: 'music' },
  sonoraf:  { n: 'Sonora Família', d: 'Até 6 contas', p: 40.9, cat: 'musica', c: '#1ed760', i: 'music' },
  gpass:    { n: 'GamePass Ultra', d: 'Centenas de jogos no console e PC', p: 59.9, cat: 'jogos', c: '#7cc61f', i: 'gamepad' },
  pstation: { n: 'PlayZone Plus', d: 'Online e jogos do mês', p: 49.9, cat: 'jogos', c: '#2f6bff', i: 'gamepad' },
  nuvem:    { n: 'Nuvem 2 TB', d: 'Backup de fotos e arquivos', p: 34.9, cat: 'apps', c: '#7cc4ff', i: 'cloud' },
  ia:       { n: 'IA Pro', d: 'Assistente de inteligência artificial', p: 110, cat: 'apps', c: '#a78bfa', i: 'sparkle' },
  design:   { n: 'Estúdio Criativo', d: 'Edição de foto e vídeo', p: 89, cat: 'apps', c: '#ff7ab6', i: 'edit' },
  frete:    { n: 'Entrega Já+', d: 'Frete grátis e cupons', p: 14.9, cat: 'apps', c: '#ff8a3d', i: 'box' },
  academia: { n: 'Academia Black', d: 'Todas as unidades do país', p: 159.9, cat: 'vida', c: '#ffc94d', i: 'heart' },
  saude:    { n: 'Plano de Saúde Top', d: 'Quarto privativo, nacional', p: 2900, cat: 'vida', c: '#2fc3e0', i: 'shield' },
  personal: { n: 'Personal Trainer', d: '3x por semana em casa', p: 2400, cat: 'vida', c: '#6ee7a8', i: 'user' },
  chef:     { n: 'Chef Particular', d: 'Refeições todo dia em casa', p: 18000, cat: 'luxo', c: '#ffc94d', i: 'star' },
  seguranca:{ n: 'Segurança Particular', d: 'Equipe 24h com escolta', p: 85000, cat: 'luxo', c: '#9aa3b5', i: 'shield' },
  jato:     { n: 'Jato Compartilhado', d: 'Cota de 50 horas de voo por ano', p: 420000, cat: 'luxo', c: '#7cc4ff', i: 'plane' },
  heli:     { n: 'Helicóptero Plano Mensal', d: '20 horas de voo por mês', p: 180000, cat: 'luxo', c: '#ff8a3d', i: 'plane' },
  concierge:{ n: 'Concierge 24h', d: 'Reservas, viagens e pedidos impossíveis', p: 25000, cat: 'luxo', c: '#a78bfa', i: 'crown' },
  vinhos:   { n: 'Clube de Vinhos Raros', d: '6 garrafas premiadas por mês', p: 9000, cat: 'luxo', c: '#c0392b', i: 'gift' },
  iate:     { n: 'Marina e Iate Clube', d: 'Vaga, marinheiro e manutenção', p: 60000, cat: 'luxo', c: '#2fc3e0', i: 'anchor' },
};

/* ---------- Monta itens e a arvore ---------- */
const ITEMS = {};
function slug(s) { return s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, ''); }
function addItem(o) { ITEMS[o.id] = o; return o.id; }

function brandNodes(src, kind, pre) {
  return Object.keys(src).map(function (b) {
    const def = src[b];
    const ids = def.m.map(function (mm) {
      return addItem({ id: pre + '_' + slug(b) + '_' + slug(mm[0]), name: mm[0], brand: b, price: mm[1], kind: kind, lvl: def.lvl || 0 });
    });
    return { id: pre + '_' + slug(b), name: b, items: ids, lvl: def.lvl || 0, brand: 1 };
  });
}
function listNode(id, name, icon) {
  const L = LISTS[id];
  const ids = L.items.map(function (it) {
    const ex = it[2] || {};
    return addItem({ id: id + '_' + slug(it[0]), name: it[0], price: it[1], kind: L.kind, vagas: ex.vagas, lvl: ex.lvl || 0 });
  });
  return { id: id, name: name, icon: icon, items: ids };
}

const TREE = {
  id: 'root', name: 'Seu bilhão', icon: 'coin', children: [
    { id: 'veic', name: 'Veículos', icon: 'car', color: '#7cc4ff', children: [
      { id: 'carros', name: 'Carros', icon: 'car', children: brandNodes(CARS, 'carro', 'car') },
      { id: 'motos', name: 'Motos', icon: 'moto', children: brandNodes(MOTOS, 'moto', 'moto') },
      listNode('nautica', 'Náutica', 'boat'),
      listNode('aereo', 'Aéreo', 'plane'),
    ] },
    { id: 'imov', name: 'Imóveis', icon: 'home', color: '#6ee7a8', children: [
      listNode('casas', 'Casas', 'home'),
      listNode('aptos', 'Apartamentos', 'building'),
      listNode('rural', 'Rural & Luxo', 'crown'),
      { id: 'terrenos', name: 'Terrenos', icon: 'map', action: 'map' },
    ] },
    { id: 'lazer', name: 'Casa & Lazer', icon: 'pool', color: '#5ee0e6', children: [
      listNode('piscinas', 'Piscinas', 'pool'),
      listNode('conforto', 'Conforto', 'sparkle'),
      listNode('eletro', 'Móveis & Eletro', 'home'),
    ] },
    { id: 'hobby', name: 'Hobbies & Pets', icon: 'paw', color: '#8ce99a', children: [
      listNode('pets', 'Pets', 'paw'),
      listNode('esportes', 'Esportes & Hobbies', 'dumbbell'),
    ] },
    { id: 'tech', name: 'Tecnologia', icon: 'gamepad', color: '#a78bfa', children: [
      listNode('games', 'Videogames', 'gamepad'),
      listNode('celulares', 'Celulares', 'phone'),
      listNode('pcs', 'Computadores', 'laptop'),
      listNode('tvs', 'TV & Som', 'tv'),
    ] },
    { id: 'moda', name: 'Moda', icon: 'shirt', color: '#ff7ab6', children: [
      listNode('roupas', 'Roupas', 'shirt'),
      listNode('tenis', 'Tênis', 'shoe'),
      listNode('bolsas', 'Bolsas', 'bag'),
      listNode('relogios', 'Relógios', 'watch'),
      listNode('joias', 'Joias', 'gem'),
      listNode('perfumes', 'Perfumes', 'sparkle'),
      listNode('colecao', 'Arte & Coleção', 'crown'),
    ] },
    { id: 'exp', name: 'Experiências', icon: 'globe', color: '#ffa45c', children: [
      listNode('viagens', 'Viagens', 'plane'),
      listNode('eventos', 'Eventos', 'ticket'),
      listNode('passeios', 'Rolês', 'star'),
    ] },
    { id: 'pres', name: 'Presentes', icon: 'gift', color: '#ff8f8f', children: [
      listNode('presentes', 'Para quem você ama', 'gift'),
      listNode('caridade', 'Caridade', 'heart'),
    ] },
    { id: 'custom', name: 'Personalizado', icon: 'sparkle', color: '#ffc94d', action: 'custom' },
  ],
};

/* indice: no -> cor herdada e lista de itens da subarvore */
const NODE = {};
(function index(n, color, parent) {
  n.color = n.color || color || '#ffc94d';
  n.parent = parent || null;
  NODE[n.id] = n;
  if (n.children) n.children.forEach(function (c) { index(c, n.color, n.id); });
})(TREE);
