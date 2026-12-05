// Draws the Mermaid diagrams of the documentation site. The pages write them as [source,mermaid] blocks, which GitHub
// draws itself; Antora turns them into <pre><code class="language-mermaid">. Each such block is replaced by a
// <pre class="mermaid"> with the diagram's text, which Mermaid then draws.
//
// Mermaid is served from the site itself (vendor/mermaid/, copied from node_modules by .github/scripts/build-docs.sh,
// at the version in package-lock.json), so the site loads nothing from third parties. Only the diagram types a page
// uses are loaded.
import mermaid from "./vendor/mermaid/mermaid.esm.min.mjs";

for (const code of document.querySelectorAll("pre > code.language-mermaid")) {
  const diagram = document.createElement("pre");
  diagram.className = "mermaid";
  // textContent, not innerHTML: highlight.js may already have wrapped parts of it in <span>s.
  diagram.textContent = code.textContent;
  // Antora wraps the <pre> in <div class="content"> inside <div class="listingblock">; only the <pre> is replaced.
  code.parentElement.replaceWith(diagram);
}

mermaid.initialize({ startOnLoad: false });
await mermaid.run();
