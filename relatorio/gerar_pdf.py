"""Gera relatorio/Relatorio_Final.pdf a partir de relatorio/Relatorio_Final.md.

Uso (na pasta raiz do projeto ou em qualquer outra):
    python relatorio/gerar_pdf.py

Requisitos:
    - Python 3 com o pacote markdown (pip install markdown);
    - Microsoft Edge ou Google Chrome instalado (usado em modo headless para imprimir o PDF).
      Para usar outro navegador baseado em Chromium, defina a variavel de ambiente NAVEGADOR
      com o caminho do executavel.

O script converte o Markdown em HTML com um estilo de impressao (A4, numeracao de paginas,
capa separada e fluxo continuo das secoes) e pede ao navegador para salvar a pagina em PDF.
"""
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

try:
    import markdown
except ImportError:
    sys.exit("Instale o pacote markdown antes: pip install markdown")

PASTA = Path(__file__).resolve().parent
ORIGEM = PASTA / "Relatorio_Final.md"
DESTINO = PASTA / "Relatorio_Final.pdf"

ESTILO = """
@page {
  size: A4;
  margin: 17.5mm 18mm;
  @bottom-center { content: counter(page); font: 9pt "Segoe UI", Arial, sans-serif; color: #576776; }
}
body {
  margin: 0;
  color: #202833;
  font: 11pt/1.46 "Segoe UI", Calibri, Arial, sans-serif;
}
h1, h2, h3, h4 {
  color: #193c58;
  line-height: 1.18;
  break-inside: avoid;
  break-after: avoid;
}
h2 {
  font-size: 17pt;
  margin: 17pt 0 7pt;
  padding-bottom: 4pt;
  border-bottom: 1.3pt solid #345973;
}
main > h2:first-child { margin-top: 0; }
h3 { font-size: 13pt; margin: 13pt 0 5pt; }
h2 + h3 { margin-top: 7pt; }
h4 { font-size: 11.5pt; margin: 10pt 0 4pt; }
p, li { orphans: 2; widows: 2; }
p { margin: 0 0 7pt; }
ol, ul { margin: 3pt 0 7pt; padding-left: 19pt; }
li { margin: 2pt 0; }
p:has(+ pre), p:has(+ table), ul:has(> li:only-child):has(+ pre) { break-after: avoid; }
a { color: #193c58; }
code { font: 0.91em Consolas, "Courier New", monospace; }
pre {
  margin: 5pt 0 8pt;
  padding: 6pt 9pt;
  border-left: 2pt solid #9bafbf;
  background: #f4f6f8;
  font: 9.25pt/1.29 Consolas, "Courier New", monospace;
  orphans: 5;
  widows: 5;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  box-decoration-break: clone;
}
pre code { font: inherit; }
pre:has(.language-csv, .language-bat, .language-powershell) { break-inside: avoid; }
table {
  border-collapse: collapse;
  width: 100%;
  margin: 5pt 0 8pt;
  font-size: 9.5pt;
  line-height: 1.31;
}
thead { display: table-header-group; break-after: avoid; }
tr { break-inside: avoid; }
th, td {
  padding: 3.5pt 5pt;
  border: 0.65pt solid #bfccd5;
  text-align: left;
  vertical-align: top;
}

/* Reserva largura para os nomes e as quatro colunas de atividades da equipe. */
table:has(th:nth-child(5)) { table-layout: fixed; break-inside: avoid; line-height: 1.23; }
table:has(th:nth-child(5)) th, table:has(th:nth-child(5)) td { box-sizing: border-box; overflow-wrap: break-word; padding: 2.8pt 4pt; }
table:has(th:nth-child(5)) th:nth-child(1) { width: 13%; }
table:has(th:nth-child(5)) th:nth-child(2) { width: 30%; }
table:has(th:nth-child(5)) th:nth-child(3) { width: 25%; }
table:has(th:nth-child(5)) th:nth-child(4) { width: 18%; }
table:has(th:nth-child(5)) th:nth-child(5) { width: 14%; }
table:has(th:nth-child(5)) ~ table :is(td, th) { padding: 2.8pt 4pt; }
th { background: #e7eef3; color: #193c58; }
.capa { break-after: page; border-top: 3pt solid #345973; margin-top: 9mm; padding-top: 12mm; }
.capa h1 { font-size: 32pt; max-width: 145mm; text-wrap: balance; margin: 4mm 0 5mm; }
.capa p { font-size: 11.5pt; margin: 0 0 3.5mm; }
.capa p:first-of-type { font-size: 13pt; margin-bottom: 15mm; color: #345973; }
.capa hr { border: 0; border-top: 0.8pt solid #bfccd5; margin: 23mm 0 9mm; }
.capa hr:last-child { display: none; }
.capa hr + p { font-size: 14pt; color: #193c58; }
.capa ol { padding-left: 19pt; margin: 2mm 0 0; }
.capa li { padding: 2.5mm 0; }
"""


def localizar_navegador():
    """Procura o Edge ou o Chrome nos caminhos padrao do Windows (ou usa a variavel NAVEGADOR)."""
    candidatos = [os.environ.get("NAVEGADOR")]
    for base in (os.environ.get("ProgramFiles(x86)"), os.environ.get("ProgramFiles"), os.environ.get("LOCALAPPDATA")):
        if base:
            candidatos.append(os.path.join(base, "Microsoft", "Edge", "Application", "msedge.exe"))
            candidatos.append(os.path.join(base, "Google", "Chrome", "Application", "chrome.exe"))
    candidatos += [shutil.which(n) for n in ("msedge", "chrome", "google-chrome", "chromium")]
    for caminho in candidatos:
        if caminho and os.path.isfile(caminho):
            return caminho
    sys.exit("Navegador nao encontrado. Instale o Edge ou o Chrome, ou defina a variavel NAVEGADOR.")


def main():
    texto = ORIGEM.read_text(encoding="utf-8")
    corpo = markdown.markdown(texto, extensions=["extra", "sane_lists"])
    capa, primeiro_titulo, secoes = corpo.partition("<h2>")
    if primeiro_titulo:
        corpo = f'<header class="capa">{capa}</header><main>{primeiro_titulo}{secoes}</main>'

    html = (
        "<!doctype html><html lang='pt-BR'><head><meta charset='utf-8'>"
        f"<title>Trabalho 3 - Grafos</title><style>{ESTILO}</style></head><body>{corpo}</body></html>"
    )

    navegador = localizar_navegador()
    with tempfile.TemporaryDirectory() as temporaria:
        pagina = Path(temporaria) / "relatorio.html"
        pagina.write_text(html, encoding="utf-8")
        # Perfil temporario: evita conflito com uma janela do navegador que ja esteja aberta.
        perfil = Path(temporaria) / "perfil"
        comando = [
            navegador, "--headless", "--disable-gpu", "--no-pdf-header-footer",
            f"--user-data-dir={perfil}", f"--print-to-pdf={DESTINO}", pagina.as_uri(),
        ]
        subprocess.run(comando, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=120)

    if not DESTINO.is_file():
        sys.exit("O navegador terminou sem gerar o PDF.")
    print(f"PDF gerado: {DESTINO}")


if __name__ == "__main__":
    main()
