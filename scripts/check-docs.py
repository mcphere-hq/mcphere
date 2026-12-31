"""Validate repository-relative links, translated examples and the MCP catalog."""
import json
import re
from pathlib import Path
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / "docs"


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def blocks(path, lang):
    return re.findall(r"```" + lang + r"\n(.*?)\n```", path.read_text(encoding="utf-8"), re.S)


def main():
    pages = [*ROOT.glob("*.md"), *DOCS.rglob("*.md"), ROOT / "website/README.md"]
    count = 0
    for page in pages:
        text = page.read_text(encoding="utf-8")
        require(text.count("```") % 2 == 0, f"Unclosed code block in {page}")
        for raw in re.findall(r"\]\(([^)]+)\)", text):
            link = urlsplit(raw)
            if link.scheme or link.netloc or not link.path:
                continue
            target = (page.parent / unquote(link.path)).resolve()
            require(target.is_relative_to(ROOT) and target.exists(), f"{page}: invalid link {raw}")
            count += 1
    guides = {lang: {p.relative_to(DOCS / lang) for p in (DOCS / lang).rglob("*.md")}
              for lang in ("en", "ru")}
    require(guides["en"] and guides["en"] == guides["ru"], "Guide translations differ")
    for topic in sorted(guides["en"]):
        require(blocks(DOCS / "en" / topic, "sh") == blocks(DOCS / "ru" / topic, "sh"),
                f"{topic}: shell examples differ")
    require(blocks(ROOT / "README.md", "sh") == blocks(ROOT / "README.ru.md", "sh"),
            "README shell examples differ")
    example = json.loads((ROOT / "examples/vscode-mcp.json").read_text())
    source = (ROOT / "src/main/java/ru/mcphere/mcp/CatalogTools.java").read_text()
    tools = set(re.findall(r'@McpTool\(name="([^"]+)"', source))
    require(len(tools) == 4, "Review the MCP guide and tool list")
    for lang in guides:
        guide = DOCS / lang / "common/mcp.md"
        require([json.loads(b) for b in blocks(guide, "json")] == [example], f"{lang}: MCP example")
        for tool in tools:
            for page in (guide, DOCS / "API.md"):
                require(f"`{tool}`" in page.read_text(), f"{page}: missing {tool}")
    print(f"{count} local links, {len(guides['en'])} bilingual topics, {len(tools)} tools checked")


if __name__ == "__main__":
    main()
