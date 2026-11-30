"""Gera relatorio/Relatorio_Final.pdf a partir de relatorio/Relatorio_Final.md.

Uso (na pasta raiz do projeto ou em qualquer outra):
    python relatorio/gerar_pdf.py

Requisitos:
    - Python 3 com o pacote markdown (pip install markdown);
    - Microsoft Edge ou Google Chrome instalado (usado em modo headless para imprimir o PDF).
      Para usar outro navegador baseado em Chromium, defina a variavel de ambiente NAVEGADOR
      com o caminho do executavel.

O script converte o Markdown em HTML com um estilo de impressao (A4, numeracao de paginas,
cada secao principal em uma nova pagina) e pede ao navegador para salvar a pagina em PDF.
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
  margin: 22mm 20mm 20mm 20mm;
  @bottom-center { content: counter(page); font: 9pt "Segoe UI", Arial, sans-serif; color: #666; }
}
body { font: 10.5pt/1.5 "Segoe UI", Calibri, Arial, sans-serif; color: #1a1a1a; }
h1 { font-size: 22pt; margin: 0 0 18pt; color: #12355b; }
h2 { font-size: 16pt; color: #12355b; border-bottom: 2px solid #12355b; padding-bottom: 3pt;
     margin-top: 0; break-before: page; }
h3 { font-size: 12.5pt; color: #12355b; margin-top: 16pt; break-after: avoid; }
h4 { font-size: 11pt; margin-top: 12pt; break-after: avoid; }
p, li { text-align: justify; }
a { color: #12355b; }
code { font: 9pt Consolas, "Courier New", monospace; background: #f1f3f5; padding: 0 2px; border-radius: 2px; }
pre { background: #f6f8fa; border: 1px solid #d8dee4; border-radius: 4px; padding: 7pt 9pt;
      white-space: pre-wrap; word-break: break-word; break-inside: avoid; }
pre code { background: none; padding: 0; font-size: 8.5pt; line-height: 1.35; }
table { border-collapse: collapse; width: 100%; margin: 8pt 0 12pt; font-size: 9pt; break-inside: auto; }
tr { break-inside: avoid; }
th, td { border: 1px solid #c9d1d9; padding: 3pt 5pt; vertical-align: top; text-align: left; }
th { background: #e8eef5; }
hr { border: none; border-top: 1px solid #c9d1d9; margin: 14pt 0; }
mark { background: #fff3a3; padding: 0 2px; }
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
    # Cada secao (h2) comeca em uma nova pagina; a primeira pagina fica com a capa e o sumario.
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
