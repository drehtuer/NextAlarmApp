// Turns OpenSpec's Markdown into pages of the documentation site: every spec (openspec/specs/<capability>/spec.md) and
// every change in progress (openspec/changes/<change>/, its proposal, design and tasks). Antora only reads AsciiDoc,
// so the Markdown is rendered to HTML with markdown-it and put into an AsciiDoc page as a passthrough block.
// Called by build-docs.sh; see docs/development.adoc#documentation-site.
//
// Usage: node specs-to-antora.mjs <openspec directory> <pages directory>
// Writes spec-<capability>.adoc and change-<change>.adoc, and prints the navigation entries for them.
import { readdirSync, readFileSync, existsSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import MarkdownIt from "markdown-it";

const [openspecDir, pagesDir] = process.argv.slice(2);

// Renders Markdown, with every heading `shift` levels lower. Headings get IDs as on the AsciiDoc pages
// ("Requirement: Ring timeout" -> requirement-ring-timeout), so that the site's "Contents" box lists them.
const render = (markdown, shift) => {
  const md = new MarkdownIt({ html: false, linkify: true });
  md.core.ruler.push("headings", (state) => {
    const seen = new Map();
    state.tokens.forEach((token, i) => {
      if (token.type !== "heading_open" && token.type !== "heading_close") return;
      token.tag = `h${Math.min(Number(token.tag.slice(1)) + shift, 6)}`;
      if (token.type === "heading_close") return;
      const base = state.tokens[i + 1].content.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "");
      const count = seen.get(base) ?? 0;
      seen.set(base, count + 1);
      token.attrSet("id", count ? `${base}-${count + 1}` : base);
    });
  });
  return md.render(markdown).trimEnd();
};

const page = (title, source, html) =>
  [`= ${title}`, "", `Source: link:{url-openspec}/${source}[openspec/${source}]`, "", "++++", html, "++++", ""].join("\n");

const directories = (path) =>
  existsSync(path)
    ? readdirSync(path, { withFileTypes: true })
        .filter((entry) => entry.isDirectory() && entry.name !== "archive")
        .map((entry) => entry.name)
        .sort()
    : [];

// Specs: the spec's own title ("# alarm-planning Specification") becomes the page title.
const specs = directories(join(openspecDir, "specs")).filter((name) =>
  existsSync(join(openspecDir, "specs", name, "spec.md")),
);
for (const name of specs) {
  const markdown = readFileSync(join(openspecDir, "specs", name, "spec.md"), "utf8").replace(/^# .*\n/, "");
  writeFileSync(join(pagesDir, `spec-${name}.adoc`), page(`Spec: ${name}`, `specs/${name}/spec.md`, render(markdown, 0)));
}

// Changes: proposal, design and tasks one after the other, each under its own "# Proposal" etc., one level down.
const changes = directories(join(openspecDir, "changes"));
for (const name of changes) {
  const parts = ["proposal.md", "design.md", "tasks.md"]
    .map((file) => join(openspecDir, "changes", name, file))
    .filter((file) => existsSync(file))
    .map((file) => readFileSync(file, "utf8"));
  writeFileSync(join(pagesDir, `change-${name}.adoc`), page(`Change: ${name}`, `changes/${name}`, render(parts.join("\n\n"), 1)));
}

console.log(".Specifications");
specs.forEach((name) => console.log(`* xref:spec-${name}.adoc[${name}]`));
if (changes.length) {
  console.log("\n.Changes in progress");
  changes.forEach((name) => console.log(`* xref:change-${name}.adoc[${name}]`));
}
