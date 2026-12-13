# Clãs Ninja (Forge 1.20.1)

## Gerar o .jar
1. Crie um repositório no GitHub e envie o CONTEÚDO desta pasta (incluindo a pasta oculta .github).
2. Abra a aba Actions, escolha "Gerar mod" e espere terminar.
3. Baixe o artefato "mod" e coloque o .jar na pasta mods do seu Forge 1.20.1.

## Jogar
- /personagem  (menu); /personagem nome SeuNome; gire e confirme
- R: técnica da família | G: olho | H: poder supremo do olho
- Comum 40% (ex.: kazeno), Incomum 30%, Rara 20% (ex.: mizuhara, ishigane, arakai, hoshido), Lendária 10% (koguro, tsukimori)
- Zaringa: só a família Koguro (/give @s clasninja:zaringa)
- /personagem reiniciar (só com cheats/admin)

## Novidades
- Patentes por monstros derrotados: Aprendiz, Guerreiro (20), Mestre (60), Sábio (150). Cada uma dá +25 de energia máxima.
- V: Passo das sombras (Guerreiro) | B: lobo guardião (Mestre)
- Agachar parado: meditar
- Hoshido tem o Olho Hoshido (G: imunidade ao fogo | H: incendiar)
- A energia na barra de ação só aparece quando não há outro aviso recente

## 500 famílias
Veja FAMILIAS.md. Substitui a tabela antiga de famílias: 200 comuns, 120 incomuns, 130 raras com olho, 50 lendárias.

## Feras de Caudas
- /fera (lista) | /fera desafiar 1 a 20 | /fera selar (com a fera em 25% de vida ou menos)
- A de 20 caudas exige as outras 19 seladas. Se a fera morrer, desafie de novo.
- Cada fera selada dá +10 de energia máxima. N: Manto das caudas.
- Não funciona na dificuldade Pacífica.
- Espera de 5 minutos entre um desafio e outro. Feras não contam como vitória nem soltam células.

## Olho Astral (mítico)
- Célula Koguro + Célula Tsukimori na bancada = Olho Astral. Botão direito para implantar.
- Células: 2% de chance cada ao derrotar monstros, ou /celula (só as famílias Koguro e Tsukimori).
- Sem o Olho Astral não é possível selar feras.

## Deus Aurion
- /deus orar: à noite, na altura 150 ou mais, segurando um bloco de diamante (consumido). 5% de chance de receber o Olho Astral.
- /deus conceder NomeDoJogador: só admin/cheats.

## 2000 jutsus
Cada família tem 4 jutsus exclusivos (lista em FAMILIAS.md). X troca o jutsu, R usa.
Substituem as antigas técnicas únicas de família.

## Pergaminhos lendários
- 8 jutsus lendários que só se aprendem achando o pergaminho em baús de estruturas antigas.
- Botão direito no pergaminho = aprender (ele é consumido). Os jutsus aprendidos entram no ciclo do X, depois dos 4 da família, e usam R como os outros.
- /pergaminho mostra os que você já aprendeu; os que faltam aparecem como ??? com uma dica de onde procurar.
- /pergaminho dar 1 a 8: só admin/cheats (para testar).
- Onde achar: pirâmides do deserto e bastiões (Dragão de Brasas), templos da selva e postos de saqueadores (Mil Lâminas), bibliotecas das fortalezas (Julgamento do Trovão), cidades antigas (Selo da Montanha), cidades do End e postos (Véu das Sombras), tesouros enterrados, naufrágios e ruínas submarinas (Maré Ancestral), corredores das fortalezas e minas (Respiração do Sábio, muito raro), mansões, portais em ruínas e fortalezas do Nether (Selo do Vazio).
- As chances por baú ficam em Pergaminhos.java (lista LOCAIS) e são fáceis de ajustar.

## Desempenho (v11)
- Família: busca por id e sorteio por raridade agora usam índices prontos (antes varriam as 500 famílias a cada uso).
- Feras: o evento que roda para todo ser vivo agora sai cedo e só processa feras marcadas com a tag `clasninja_fera`. Feras criadas em versões anteriores não têm a tag: sem ataque especial, mas ainda podem ser seladas. Basta desafiar de novo.
- Olho passivo: o efeito só é reenviado quando faltam menos de 5s (antes, todo segundo); o brilho dos monstros também.
- Jutsus e poderes buscam só `Mob`/`Monster` (antes filtravam todos os seres vivos) e não criam mais arrays a cada uso.
- Gradle: cache e build paralelo ativados.
