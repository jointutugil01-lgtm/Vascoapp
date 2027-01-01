# Instruções para qualquer IA que trabalhe neste repositório

Colina News é um app Android (Kotlin e Jetpack Compose) de notícias e jogos do Vasco, para uso em casa. Converse em português simples: a dona do projeto não programa e testa sempre no próprio aparelho.

## Comando: "Atualizar tabela de jogos"

Quando a usuária escrever isso, ou algo parecido, siga estes passos. Não é preciso gerar APK: os aparelhos leem o arquivo da branch `main`.

1. Leia `dados/jogos.json`. **É o único arquivo a editar.**
2. Pesquise na internet a situação atual e confirme cada mudança em **duas fontes** (ge, CBF, Ferj, Conmebol, site do Vasco, 365scores). Se elas divergirem ou só houver uma, não altere e avise a usuária. Nunca preencha de memória. Procure:
   - placar dos jogos do Vasco já encerrados;
   - data, hora, local e transmissão dos próximos jogos;
   - jogos novos, como mata-mata da Copa do Brasil, da Sul-Americana e do Carioca;
   - classificação completa de cada campeonato em andamento;
   - sorteios e fases da Copa do Brasil e da Sul-Americana, para completar `caminhos`.
3. Edite o arquivo conforme o formato abaixo e atualize `atualizadoEm`.
4. Rode `python3 ferramentas/conferir_jogos.py` e corrija até aparecer `OK`. Trate os avisos.
5. Mostre à usuária um resumo do que mudou, com as fontes, e peça o ok para gravar na `main`. O pedido "Atualizar tabela de jogos" não substitui esse ok, a menos que ela diga o contrário.
6. Com o ok, faça o commit na `main` com a mensagem `Atualiza jogos e tabela (AAAA-MM-DD)`, contendo só `dados/jogos.json`.
7. Avise que os aparelhos atualizam sozinhos na próxima sincronização, ou na hora ao puxar a lista de notícias para baixo. O GitHub pode levar uns 5 minutos para liberar o arquivo novo.

### Formato dos jogos

```json
{"id": "carioca-2027-r1", "competicao": "Carioca", "fase": "1ª rodada", "data": "2027-01-13", "hora": "21:30",
 "adversario": "Madureira", "vascoEmCasa": true, "local": "Arena da Amazônia, Manaus",
 "transmissao": "Globo, SporTV", "golsVasco": 2, "golsAdversario": 0}
```

- `id`: `competição-ano-fase`, por exemplo `copa-do-brasil-2027-oitavas-ida`. **Nunca mude o id de um jogo existente**, nem quando ele for remarcado: é o que evita jogo duplicado e corrige o alerta.
- `competicao`: `Carioca`, `Brasileirão`, `Copa do Brasil` ou `Sul-Americana`, escrito exatamente assim.
- `hora`: horário de Brasília. **Sem horário confirmado, não invente: deixe o campo fora.** O app mostra a data como prevista e não agenda alerta.
- `ate`: último dia possível, quando só se conhece o intervalo ("27 ou 28 de janeiro"). Ao sair a data exata, corrija `data`, inclua `hora` e apague `ate`.
- `local` e `transmissao`: opcionais; deixe fora se não estiverem confirmados.
- `golsVasco` e `golsAdversario`: só depois do jogo encerrado, sem contar pênaltis. Se houver disputa, escreva na fase: `"Quartas, Vasco 4 a 2 nos pênaltis"`.
- Jogo cancelado ou que não existe mais: apague a linha.

### Formato das tabelas

- Cada competição tem `grupos`. Com um grupo só, `nome` é opcional.
- Em `clubes`, a **ordem das linhas é a classificação**. Preencha `v`, `e`, `d` (vitórias, empates, derrotas), `gp` e `gc` (gols pró e contra). O app calcula posição, jogos, pontos e saldo.
- `punicao`: opcional, pontos perdidos fora de campo.
- Use sempre os mesmos nomes de clube, porque o escudo depende deles: `Athletico-PR`, `Atlético-MG`, `Bragantino`, `Portuguesa-RJ`, `Sampaio Corrêa-RJ`. Clube sem escudo, brasileiro ou estrangeiro, entra em `escudos` (veja abaixo).

### Formato do mata-mata (`caminhos`)

Aparece em Jogos > Tabela, abaixo da classificação. Uma lista de fases por competição, da estreia à final:

```json
{"nome": "Oitavas de final", "datas": "12/05 a 23/06", "adversario": "Bahia", "jogos": ["copa-do-brasil-2027-oitavas-ida", "copa-do-brasil-2027-oitavas-volta"]}
```

- Saiu o sorteio: preencha `adversario`. Saíram as datas: crie os jogos na lista `jogos` e ponha os ids deles na fase. O app mostra placar, data e a soma de ida e volta.
- `datas` e `detalhe` são textos livres e opcionais. `aviso` é a frase acima das fases: atualize ou apague quando envelhecer.
- Vasco eliminado: apague as fases seguintes e escreva no `aviso` em que fase a campanha terminou.
- Sul-Americana: depois do sorteio dos grupos, crie também a tabela do grupo do Vasco em `tabelas`, com todos os clubes zerados. Apague a fase `Playoff` se o Vasco terminar em 1º.

### Escudos novos (`escudos`)

`"Nome igual ao usado no arquivo": "Título exato da página do clube na Wikipédia em português"`. Confira que a página existe e é a do clube certo. Vale sem APK novo. Sem escudo, o app mostra a sigla.

## Regras do projeto

- O `SPEC.md` descreve a primeira versão do app e é só histórico. Em caso de conflito, valem este arquivo e o código.
- **Só mescle ou grave na `main` com o ok da usuária, pedido a cada vez.** Única exceção, autorizada por ela em 01/01/2027: a tarefa agendada de placar e tabela grava sozinha `dados/jogos.json`, e só ele, quando duas fontes concordam e o validador dá `OK`. Mudanças no app vão em branch `feat/…` ou `fix/…`.
- Mesclar na `main` uma versão nova **publica essa versão para todos** em Releases, e os aparelhos avisam que há atualização. Lembre a usuária disso ao pedir o ok.
- O GitHub Actions compila, testa e gera o APK a cada push de código. A versão fica só em `app/build.gradle.kts`.
- O repositório é público: nunca grave a chave de assinatura, senhas ou dados pessoais.
- Mudou uma tabela do banco? Aumente a versão em `ClubNewsDatabase.kt` e escreva a migração, para ninguém perder dados.
