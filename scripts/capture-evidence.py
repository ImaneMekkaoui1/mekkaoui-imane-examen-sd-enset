#!/usr/bin/env python3
"""Capture les interfaces ouvertes et les résultats des commandes réellement exécutées."""

import html
import json
import os
import subprocess
from pathlib import Path
from urllib.request import urlopen

from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[1]
ARCH = ROOT / "docs/architecture"
IMAGES = ROOT / "docs/screenshots"
EVIDENCE = ROOT / ".data/evidence"
IMAGES.mkdir(parents=True, exist_ok=True)

STYLE = """
body{margin:0;background:#f1f5fa;color:#16283e;font:16px system-ui}
main{max-width:1180px;margin:32px auto;padding:26px 34px;background:white;border:1px solid #dbe4ef;border-radius:14px}
h1{font-size:26px;margin:0 0 12px}header{border-bottom:1px solid #dbe4ef;padding-bottom:12px;margin-bottom:20px}
p{margin:0;color:#455d76}
pre{background:#14253a;border-radius:8px;color:#e5effa;padding:18px;white-space:pre-wrap;overflow-wrap:anywhere;line-height:1.36;font-size:15px}
svg{max-width:100%;height:auto;display:block;margin:auto}"""


def shell(*args):
    return subprocess.check_output(args, cwd=ROOT, text=True)


def screenshot(page, name, full=True):
    page.screenshot(path=IMAGES / f"{name}.png", full_page=full, animations="disabled")


def transcript(page, name, title, source, text):
    page.set_content(f"<meta charset=utf-8><style>{STYLE}</style><main><header>"
                     f"<h1>{html.escape(title)}</h1><p>{html.escape(source)}</p></header>"
                     f"<pre>{html.escape(text.strip())}</pre></main>")
    page.locator("main").screenshot(path=IMAGES / f"{name}.png", animations="disabled")


def diagrams(page):
    library = os.environ.get("MERMAID_DIST_URL")
    if not library:
        return
    labels = {"architecture": ("01-technical-architecture", "Architecture technique"),
              "classes": ("02-global-class-diagram", "Diagramme de classes global"),
              "cqrs": (None, "CQRS et Event Sourcing"),
              "mcp": (None, "Communication MCP"),
              "securite": (None, "Authentification et autorisation proposées")}
    for name, (image, title) in labels.items():
        source = (ARCH / f"{name}.mmd").read_text()
        page.goto(library)
        page.set_content(f"<meta charset=utf-8><style>{STYLE}</style><main><h1>{title}</h1><div id='diagram'></div></main>")
        svg = page.evaluate("""async ({ library, source }) => {
            const { default: mermaid } = await import(library + 'mermaid.esm.min.mjs');
            mermaid.initialize({startOnLoad:false, theme:'neutral', flowchart:{curve:'linear', useMaxWidth:false},
                class: {useMaxWidth:false}, sequence:{useMaxWidth:false}});
            const {svg} = await mermaid.render('diagram-svg', source);
            document.querySelector('#diagram').innerHTML = svg;
            return svg;
        }""", {"library": library, "source": source})
        (ARCH / f"{name}.svg").write_text(svg, encoding="utf-8")
        if image:
            page.locator("main").screenshot(path=IMAGES / f"{image}.png", animations="disabled")
        else:
            page.locator("#diagram").screenshot(path=ARCH / f"{name}.png", animations="disabled")


def service_views(page):
    page.goto("http://localhost:8761/", wait_until="domcontentloaded")
    page.get_by_text("TRANSFER-SERVICE", exact=True).first.wait_for()
    screenshot(page, "03-eureka-dashboard")
    page.goto("http://localhost:8024/", wait_until="domcontentloaded")
    page.get_by_text("beneficiary-service", exact=True).first.wait_for()
    screenshot(page, "04-axon-server-dashboard", full=False)
    page.get_by_role("link", name="Search", exact=True).click()
    page.get_by_text("ma.enset.transfer.TransferExecutedEvent", exact=True).first.wait_for()
    screenshot(page, "18-axon-events", full=False)

    with urlopen("http://localhost:8888/beneficiary-service/default") as response:
        model = json.load(response)
        assert model["propertySources"]
    if os.environ.get("CAPTURE_COMPOSE") == "1":
        info = json.loads(shell("docker", "compose", "exec", "-T", "beneficiary-service",
                                "curl", "-fsS", "http://localhost:8081/actuator/info"))
    else:
        with urlopen("http://localhost:8081/actuator/info") as response:
            info = json.load(response)
    assert info["configuration"] == "config-repo"
    transcript(page, "05-config-server", "Configuration centralisée",
               "GET :8888/beneficiary-service/default et GET :8081/actuator/info",
               json.dumps({"configServer": model, "configurationChargée": info}, ensure_ascii=False, indent=2))


def recorded_views(page):
    for file in sorted(EVIDENCE.glob("[0-9][0-9]-*.json")):
        if file.stem == "06-registry":
            continue
        run = json.loads(file.read_text())
        title = run.pop("title")
        if file.stem == "20-mcp-tools":
            mcp_lines = []
            for group in run.values():
                handshake = group["initialize"]
                mcp_lines.append(f"initialize → {handshake['serverInfo']['name']} · {handshake['protocolVersion']}")
                mcp_lines.append(f"tools/list → {len(group['tools/list'])} outils")
                for name, output in group["tools/call"].items():
                    content = json.loads(output["content"][0]["text"])
                    items = content if isinstance(content, list) else [content]
                    mcp_lines.append(f"tools/call {name} → {len(items)} résultat(s)")
                    if items:
                        mcp_lines.append(f"  Premier identifiant retourné : {items[0]['id']}")
                mcp_lines.append("")
            transcript(page, file.stem, title, "Relevé des échanges JSON-RPC de vérification", "\n".join(mcp_lines))
            continue
        if isinstance(run.get("response"), list) and len(run["response"]) > 4:
            run["response"] = {"éléments retournés": len(run["response"]), "quatre premiers": run["response"][:4]}
        transcript(page, file.stem, title, "Relevé du test d’intégration exécuté",
                   json.dumps(run, ensure_ascii=False, indent=2))

    maven = os.getenv("MAVEN_LOG")
    if maven:
        lines = Path(maven).read_text().splitlines()
        summary = [line for line in lines if "Tests run:" in line and "Time elapsed:" in line]
        summary.extend(lines[next(i for i, line in enumerate(lines) if "Reactor Summary" in line):])
        transcript(page, "28-maven-tests", "Compilation et tests Maven", "mvn -B verify", "\n".join(summary))
    h2 = os.getenv("H2_LOG")
    if h2:
        transcript(page, "19-h2-projections", "Projections H2 et jetons de suivi",
                   "Requêtes SQL en lecture seule sur les fichiers des deux services", Path(h2).read_text())
    transcript(page, "29-docker-containers", "État des conteneurs du POC", "docker compose ps",
               shell("docker", "compose", "ps", "--format", "table {{.Name}}\t{{.Service}}\t{{.Status}}"))
    run_id = os.getenv("GITHUB_RUN_ID")
    if run_id:
        workflow = json.loads(shell("gh", "run", "view", run_id, "--json", "headSha,url,conclusion,jobs"))
        text = f"Commit {workflow['headSha'][:12]} · {workflow['conclusion']}\n\n"
        text += "\n".join(f"{job['name']:<32} {job['status']:<12} {job['conclusion']}" for job in workflow["jobs"])
        transcript(page, "30-github-actions", "Exécution GitHub Actions", workflow["url"], text)
    transcript(page, "31-git-commits", "Historique Git", "git log --date=iso-strict",
               shell("git", "log", "-10", "--date=iso-strict", "--format=%h %ad %s"))


with sync_playwright() as playwright:
    channel = os.environ.get("PLAYWRIGHT_CHANNEL")
    browser = playwright.chromium.launch(channel=channel)
    page = browser.new_page(viewport={"width": 1440, "height": 1020}, device_scale_factor=1)
    diagrams(page)
    service_views(page)
    recorded_views(page)
    browser.close()
