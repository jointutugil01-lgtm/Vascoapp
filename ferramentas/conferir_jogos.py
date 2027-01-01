#!/usr/bin/env python3
"""Confere dados/jogos.json antes do commit. Uso: python3 ferramentas/conferir_jogos.py"""
import json
import re
import sys
from datetime import date, datetime
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
ARQUIVO = RAIZ / "dados" / "jogos.json"
COMPETICOES = ["Carioca", "Brasileirão", "Copa do Brasil", "Sul-Americana"]
CAMPOS = {"id", "competicao", "fase", "data", "ate", "hora", "adversario", "vascoEmCasa", "local", "transmissao",
          "golsVasco", "golsAdversario"}
NUMEROS = ("v", "e", "d", "gp", "gc")

erros: list[str] = []


def dia(valor, onde):
    try:
        if not re.fullmatch(r"\d{4}-\d{2}-\d{2}", str(valor)):
            raise ValueError
        return date.fromisoformat(valor)
    except ValueError:
        erros.append(f"{onde}: data inválida: {valor!r} (use AAAA-MM-DD)")
        return None


def inteiro(valor):
    return isinstance(valor, int) and not isinstance(valor, bool) and valor >= 0


def conferir_jogo(jogo, ids):
    onde = jogo.get("id") or f"jogo sem id ({jogo.get('adversario')})"
    if not re.fullmatch(r"[a-z0-9-]+", str(jogo.get("id", ""))):
        erros.append(f"{onde}: id obrigatório, só com letras minúsculas, números e hífen")
    if jogo.get("id") in ids:
        erros.append(f"{onde}: id repetido")
    ids.add(jogo.get("id"))
    for campo in sorted(set(jogo) - CAMPOS):
        erros.append(f"{onde}: campo desconhecido: {campo}")
    if jogo.get("competicao") not in COMPETICOES:
        erros.append(f"{onde}: competicao deve ser uma de {COMPETICOES}")
    for campo in ("fase", "adversario"):
        if not str(jogo.get(campo) or "").strip():
            erros.append(f"{onde}: falta {campo}")
    if not isinstance(jogo.get("vascoEmCasa"), bool):
        erros.append(f"{onde}: vascoEmCasa deve ser true ou false")
    inicio = dia(jogo.get("data"), onde)
    if "ate" in jogo:
        fim = dia(jogo["ate"], onde)
        if "hora" in jogo:
            erros.append(f"{onde}: com hora marcada, apague o campo ate")
        if inicio and fim and not 0 < (fim - inicio).days <= 10:
            erros.append(f"{onde}: ate deve ser de 1 a 10 dias depois de data")
    if "hora" in jogo and not re.fullmatch(r"([01]\d|2[0-3]):[0-5]\d", str(jogo["hora"])):
        erros.append(f"{onde}: hora inválida (use HH:MM, horário de Brasília)")
    gols = [jogo.get("golsVasco"), jogo.get("golsAdversario")]
    if gols != [None, None]:
        if not all(inteiro(g) for g in gols):
            erros.append(f"{onde}: informe golsVasco e golsAdversario juntos, como números")
        if "hora" not in jogo:
            erros.append(f"{onde}: jogo com placar precisa de hora")
        if inicio and inicio > date.today():
            erros.append(f"{onde}: placar em jogo que ainda não aconteceu")


def conferir_grupo(grupo, onde, vistos):
    linhas = []
    for linha in grupo.get("clubes", []):
        clube = linha.get("clube")
        if clube in vistos:
            erros.append(f"{onde}: {clube} repetido")
        vistos.add(clube)
        if not clube or not all(inteiro(linha.get(n)) for n in NUMEROS):
            erros.append(f"{onde}: {clube}: preencha v, e, d, gp e gc com números")
            continue
        pontos = 3 * linha["v"] + linha["e"] - linha.get("punicao", 0)
        linhas.append((clube, (pontos, linha["v"], linha["gp"] - linha["gc"], linha["gp"])))
    for (cima, a), (baixo, b) in zip(linhas, linhas[1:]):
        if a < b:
            erros.append(f"{onde}: {baixo} deveria estar acima de {cima} (pontos, vitórias, saldo, gols: {b} contra {a})")


def conferir_caminho(caminho, ids):
    onde = f"caminho {caminho.get('competicao')}"
    if caminho.get("competicao") not in COMPETICOES or not str(caminho.get("temporada") or ""):
        erros.append(f"{onde}: competicao ou temporada inválida")
    for campo in sorted(set(caminho) - {"competicao", "temporada", "aviso", "fases"}):
        erros.append(f"{onde}: campo desconhecido: {campo}")
    if not caminho.get("fases"):
        erros.append(f"{onde}: nenhuma fase")
    for fase in caminho.get("fases", []):
        nome = f"{onde}, {fase.get('nome')}"
        if not str(fase.get("nome") or "").strip():
            erros.append(f"{onde}: fase sem nome")
        for campo in sorted(set(fase) - {"nome", "datas", "detalhe", "adversario", "jogos"}):
            erros.append(f"{nome}: campo desconhecido: {campo}")
        for jogo in fase.get("jogos", []):
            if jogo not in ids:
                erros.append(f"{nome}: o jogo {jogo} não existe na lista jogos")


def main():
    try:
        dados = json.loads(ARQUIVO.read_text(encoding="utf-8"))
    except (OSError, ValueError) as erro:
        sys.exit(f"ERRO: não foi possível ler {ARQUIVO.name}: {erro}")
    try:
        datetime.strptime(str(dados.get("atualizadoEm")), "%Y-%m-%dT%H:%M")
    except ValueError:
        erros.append("atualizadoEm: use AAAA-MM-DDTHH:MM, horário de Brasília")
    ids: set = set()
    for jogo in dados.get("jogos", []):
        conferir_jogo(jogo, ids)
    if not ids:
        erros.append("nenhum jogo no arquivo")
    competicoes = []
    for tabela in dados.get("tabelas", []):
        nome = tabela.get("competicao")
        competicoes.append(nome)
        if nome not in COMPETICOES or not str(tabela.get("temporada") or ""):
            erros.append(f"tabela {nome}: competicao ou temporada inválida")
        vistos: set = set()
        for grupo in tabela.get("grupos", []):
            conferir_grupo(grupo, " ".join(filter(None, [nome, grupo.get("nome")])), vistos)
        if vistos and "Vasco" not in vistos:
            erros.append(f"tabela {nome}: falta o Vasco")
    if len(competicoes) != len(set(competicoes)):
        erros.append("há duas tabelas da mesma competição")
    for caminho in dados.get("caminhos", []):
        conferir_caminho(caminho, ids)
    for clube, pagina in dados.get("escudos", {}).items():
        if not clube.strip() or not str(pagina or "").strip():
            erros.append(f"escudos: {clube!r} sem página")
    if erros:
        print("\n".join("ERRO: " + e for e in erros))
        sys.exit(1)
    hoje = date.today().isoformat()
    print(f"OK: {len(ids)} jogos, tabelas: {', '.join(competicoes)}.")
    for jogo in dados["jogos"]:
        if jogo.get("ate", jogo["data"]) < hoje and "golsVasco" not in jogo:
            print(f"AVISO: {jogo['id']} já passou e está sem placar.")


main()
