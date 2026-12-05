#!/usr/bin/env bash
# Builds the documentation site from README.adoc and docs/*.adoc with Antora, into build/site.
# See docs/development.adoc#documentation-site.
#
# Usage: build-docs.sh [<repository URL> [<ref>]]
#   Links that leave the documentation (to LICENSE or a workflow, say) point to the file on GitHub at <ref>.
#   Defaults: https://github.com/drehtuer/NextAlarmApp and the commit that is checked out.
# Needs `npm ci` first, for Antora and Mermaid at the versions in package-lock.json.
set -euo pipefail

root=$(cd "$(dirname "$0")/../.." && pwd)
repo=${1:-https://github.com/drehtuer/NextAlarmApp}
ref=${2:-$(git -C "$root" rev-parse HEAD)}
blob="$repo/blob/$ref"

component="$root/build/antora"
pages="$component/modules/ROOT/pages"
ui="$root/build/antora-ui"

# The component Antora reads (see antora-playbook.yml): README.adoc becomes the start page index.adoc, and the pages of
# docs/ sit next to it.
rm -rf "$component" "$ui" "$root/build/site"
mkdir -p "$pages"

cat > "$component/antora.yml" <<'EOF'
name: nextalarm
title: NextAlarm
# Versionless: the site shows the documentation of the latest release only.
version: ~
nav:
  - modules/ROOT/nav.adoc
EOF

# Rewrites one page for Antora. The sources stay as they are, because they are also read on GitHub, where their links
# work as written:
# - The include of docs/.attributes-page.adoc goes: Antora takes the attributes from antora-playbook.yml.
# - In README.adoc, xref:docs/<page>.adoc becomes xref:<page>.adoc, as the pages are now next to each other.
# - In docs/, xref:../README.adoc becomes xref:index.adoc.
# - Every other relative link leaves the site and goes to the file on GitHub at the given ref.
stage() {
    local source=$1 target=$2
    sed -E \
        -e '/^include::(docs\/)?\.attributes-page\.adoc\[\]$/d' \
        -e 's#xref:docs/#xref:#g' \
        -e 's#xref:\.\./README\.adoc#xref:index.adoc#g' \
        -e "s#link:\.\./#link:${blob}/#g" \
        -e "s#link:([A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*)\[#link:${blob}/\1[#g" \
        "$source" > "$target"
}

stage "$root/README.adoc" "$pages/index.adoc"
for page in "$root"/docs/*.adoc; do
    stage "$page" "$pages/$(basename "$page")"
done

# The navigation, in the order of README.adoc's list of documents. A page missing from the list is added at the end,
# so that a new page is never unreachable.
order=(index architecture screens design state_machines open_questions development TODO STATUS SECURITY)
{
    for name in "${order[@]}"; do
        echo "* xref:$name.adoc[]"
    done
    for page in "$pages"/*.adoc; do
        name=$(basename "$page" .adoc)
        [[ " ${order[*]} " == *" $name "* ]] || echo "* xref:$name.adoc[]"
    done
} > "$component/modules/ROOT/nav.adoc"

# The supplemental UI files: .github/pages/ui, plus Mermaid's browser build. Only the ES module build and its chunks are
# copied, without source maps; the chunk of a diagram type is loaded when a page uses it.
mermaid="$root/node_modules/mermaid/dist"
mkdir -p "$ui/js/vendor/mermaid/chunks/mermaid.esm.min"
cp -r "$root/.github/pages/ui/." "$ui/"
cp "$mermaid/mermaid.esm.min.mjs" "$ui/js/vendor/mermaid/"
cp "$mermaid"/chunks/mermaid.esm.min/*.mjs "$ui/js/vendor/mermaid/chunks/mermaid.esm.min/"

cd "$root"
npx --no-install antora --fetch antora-playbook.yml
echo "Built $(find build/site -name '*.html' | wc -l) pages into build/site/"
