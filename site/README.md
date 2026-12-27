# The SolisCode Common website

The website of SolisCode Common, served at <https://soliscode.com/soliscode-common>: a landing page and the user guide.

Built with [Astro](https://astro.build) and the shared
[SolisCode web kit](https://github.com/soliscode/soliscode-webkit), and deployed to Cloudflare Workers as static
assets. It is [SolisCode Test's site](https://github.com/soliscode/soliscode-test/tree/main/site)
(soliscode/soliscode-test#84), copied, with this project's base path, Worker, links, landing page and guide navigation.
It is a standalone npm project: it has its own `package.json` and `node_modules`, and the libraries' Maven build, their
gates and the git hooks never read it (#64). The API reference is not here: it is the Javadoc on GitHub Pages,
<https://soliscode.github.io/soliscode-common/latest/>, which the site links to.

## Requirements

- Node 22.23.4 or later (Astro 7.5.2's minimum; see `.nvmrc`), for the website only: the libraries' build needs
  Java and Maven alone
- A Cloudflare login for deploying (`npx wrangler login`, once per machine)

## Commands

Run these in `site/`, not the repository's root: the site reads `../README.md`, `../RELEASES.md` and
`../docs/user-guide/` from there.

| Command           | What it does                                                     |
| ----------------- | ---------------------------------------------------------------- |
| `npm ci`          | Install the dependencies the lockfile names                      |
| `npm run dev`     | Local dev server at <http://localhost:4321/soliscode-common/>    |
| `npm run build`   | Build the site into `dist/soliscode-common/`                     |
| `npm run preview` | Serve the built site at <http://localhost:4321/soliscode-common/> |
| `npm run deploy`  | Build, then upload to Cloudflare: only on the user's word        |

`npx wrangler deploy --dry-run` checks `wrangler.jsonc` and the built files without uploading. After `npm run build`,
`npx wrangler dev` serves `dist/` with Cloudflare's own asset handling (trailing-slash redirects, the 404 page), so it
is the closest local check of the deployed site.

## Where the text comes from

Nothing on the site is written only here: the repository's Markdown is the one source.

- **Read at build time, so it follows the repository:**
  - the user guide, every page of `docs/user-guide/` but the `_template.md` files, read in place by the content
    collection in `src/content.config.ts`;
  - on the landing page (`src/lib/readme.ts`): the pitch, the opening example, the "Why SolisCode Common?" bullets,
    the Maven Central paragraph, the `common-collection` dependency and the `common-core` paragraph after it, the
    requirements, "Not a good fit if", the quick start, its output and its "Next" paragraph, and the licence,
    contributing and getting-help text, from `README.md`; the newest release and its date, from the first
    `## X.Y.Z — YYYY-MM-DD` heading of `RELEASES.md`.
- **Written here:** the headings and the hero's title, the guide's sidebar labels and order (`src/data/guide-nav.ts`),
  the links' labels, and the 404 page.

The build fails, rather than publish something wrong, when:
- `README.md` lacks a section or paragraph the landing page reads;
- a version in the README or in `docs/user-guide/getting-started/installation.md` is not the newest release in
  `RELEASES.md`: each `<version>` of an xml block that names `common-core` or `common-collection`, and each
  `com.soliscode:common-core` or `common-collection` coordinate (also in `mvn dependency:tree`'s `:jar:` form);
- the text it reads from `README.md` has Markdown the landing page's small renderer does not know (it knows code spans,
  `**bold**`, `*emphasis*` and `[text](url)`; an autolink, HTML, an entity, a backslash escape, `_emphasis_`, a link
  title or a reference link fails the build rather than show its raw syntax);
- a relative link in the guide points at a file that does not exist (`src/lib/guide-links.mjs`);
- a guide page is missing from the sidebar's list, or the list names a page that does not exist.

## The user guide

Each `docs/user-guide/<path>.md` is the page `/soliscode-common/guide/<path>/`, and a folder's `README.md` is the
folder's page (`docs/user-guide/README.md` is `/soliscode-common/guide/`). Relative links are rewritten: to a guide
page, to its URL here, anchor kept; to anything else in the repository, to its GitHub URL on `main`. Images are left
as they are.

- **Code blocks** have the web kit's `CodeBlock` look and copy button (`src/lib/guide-code.mjs`). Syntax highlighting
  is off: Astro's highlighter writes colours inline.
- **Mermaid diagrams** are drawn in the browser (`src/components/Mermaid.astro`), in the kit's colours, and drawn again
  when the theme changes.
- **A new guide page** needs a line in `src/data/guide-nav.ts`, or the build fails.

## Layout

- `src/pages/index.astro`: the landing page
- `src/pages/guide/[...slug].astro`: every user-guide page
- `src/pages/404.astro`: the not-found page
- `src/layouts/GuideLayout.astro`: header, the guide's sidebar (`DocsNav`), the page and footer
- `src/components/`: the site's header and footer, and the Mermaid renderer
- `src/data/links.ts`: shared URLs and `url()`, which adds the `/soliscode-common` base to internal links
- `src/lib/`: the README reader, the guide's link and code-block plugins, and the guide's paths
- `astro.config.mjs`: `site`, `base: '/soliscode-common'`, `outDir: './dist/soliscode-common'` and the Markdown plugins
- `wrangler.jsonc`: the Cloudflare Worker `soliscode-common-site` and its route

The hand-written `.astro`, `.ts`, `.mjs` and `.jsonc` files carry the repository's copyright header, as its scripts do.

## When to deploy

The deployed site is a snapshot of `main` when it was built. Deploy it by hand, and only on the user's word (it is on
`CLAUDE.md`'s approval list):
- **after each release**, in this order: the release; Central lists it
  (`https://repo1.maven.org/maven2/com/soliscode/common-collection/<version>/`); the first task after the release moves
  the version in `README.md` and the user guide; then the deploy. Until that move, the build fails on the version, as it
  should: the release's commit changes only `RELEASES.md`;
- **between releases**, only while every entry under `## Unreleased` in `RELEASES.md` is true of the released
  libraries (none, or the website's own): the user guide says it describes the newest release, and `main`'s pages
  change with each task.

## How deploying works

`npm run deploy` builds the site and runs `wrangler deploy`, which uploads `dist/` as the static assets of the Worker
`soliscode-common-site`. The Worker has no code.

- **Routes, not a custom domain.** The homepage Worker owns `soliscode.com` as a custom domain. This Worker claims
  everything under `soliscode.com/soliscode-common` with one route, `soliscode.com/soliscode-common*`, which takes
  precedence, so the homepage repository needs no changes. It ends in `*`, not `/*`: Cloudflare matches a route
  against the whole URL, query string included, so only such a pattern matches `/soliscode-common?utm_source=x`. It
  also matches `/soliscode-common<anything>`, which no other site uses; a more specific route wins over it.
- **Paths.** Cloudflare looks up an asset by the full request path. Astro builds into `dist/soliscode-common/` and
  Wrangler serves `dist/`, so `/soliscode-common/guide/` finds `dist/soliscode-common/guide/index.html`.
  `wrangler deploy` prints a warning that the routes "will attempt to serve Assets on a configured path"; that is this
  mapping, and expected.
- **Trailing slashes.** `/soliscode-common` and `/soliscode-common/guide` redirect (307) to `/soliscode-common/` and
  `/soliscode-common/guide/` (`html_handling` default, `auto-trailing-slash`).
- **Not found.** `not_found_handling: "404-page"` serves the nearest `404.html` with status 404, which for any path
  under `/soliscode-common/` is `dist/soliscode-common/404.html`.
  A path the route takes that is not under `/soliscode-common/`, such as a mistyped `/soliscode-commons`, has no
  `404.html` above it (the build writes none to `dist/`), so it gets Cloudflare's plain 404, not the homepage's.

After a deploy, check <https://soliscode.com/soliscode-common>, <https://soliscode.com/soliscode-common/> and
<https://soliscode.com/soliscode-common?utm_source=x> (each reaching the landing page), a guide page, a missing
page (the SolisCode Common 404), and that <https://soliscode.com/test>,
<https://soliscode.com/sunbeam> and <https://soliscode.com/> are unchanged.

## Updating the dependencies

Astro, `@astrojs/markdown-remark` (the Markdown pipeline the plugins run on; Astro 7's default is another) and
`mermaid` are pinned exactly, the web kit by tag, Wrangler as `^4`, and `package-lock.json` is committed. To move the
web kit to a new version:

```sh
npm install github:soliscode/soliscode-webkit#vX.Y.Z
```
