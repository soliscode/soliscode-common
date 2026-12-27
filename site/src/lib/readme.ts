// Copyright 2025 Evan Bergstrom
// SPDX-License-Identifier: Apache-2.0
//
// The landing page's facts, read at build time from the repository's README.md and RELEASES.md, so that the page
// says what they say. Each reader throws, failing the build, when the text it looks for is not there.
import { readFileSync } from 'node:fs';
import path from 'node:path';
import { REPO_ROOT, repoLink } from './guide-links.mjs';

const README_PATH = path.join(REPO_ROOT, 'README.md');
const INSTALLATION_PATH = path.join(REPO_ROOT, 'docs', 'user-guide', 'getting-started', 'installation.md');
// Line endings normalised, so that a checkout with CRLF endings (Git for Windows' core.autocrlf) reads the same.
const read = (file: string) => readFileSync(file, 'utf8').replace(/\r\n?/g, '\n');
const README = read(README_PATH);
const RELEASES = read(path.join(REPO_ROOT, 'RELEASES.md'));
const INSTALLATION = read(INSTALLATION_PATH);

function fail(what: string): never {
  throw new Error(`site/src/lib/readme.ts: ${what}`);
}

/** The text of the README's `## <title>` section, up to the next `## ` heading. */
function section(title: string): string {
  const start = README.indexOf(`\n## ${title}\n`);
  if (start === -1) fail(`README.md has no "## ${title}" section`);
  const body = README.slice(start + title.length + 5);
  const end = body.search(/\n## /);
  return end === -1 ? body : body.slice(0, end);
}

/** The fenced code blocks of a text, in order. */
function fences(text: string, language: string): string[] {
  const re = new RegExp('```' + language + '\\n([\\s\\S]*?)\\n```', 'g');
  return [...text.matchAll(re)].map((m) => m[1]);
}

/** The newest release: the first `## X.Y.Z — YYYY-MM-DD` heading of RELEASES.md, whose entries are newest first. */
export const release = (() => {
  const m = RELEASES.match(/^## (\d+\.\d+\.\d+) — (\d{4}-\d{2}-\d{2})$/m);
  if (!m) fail('RELEASES.md has no "## X.Y.Z — YYYY-MM-DD" heading');
  return { version: m[1], date: m[2] };
})();

/**
 * The versions a text names for the libraries: each `<version>` of an xml block that names `common-core` or
 * `common-collection`, and each `com.soliscode:common-core:X.Y.Z` or `common-collection:X.Y.Z` coordinate (also as
 * `mvn dependency:tree` prints it, `common-core:jar:X.Y.Z`).
 */
function versionsIn(text: string): string[] {
  const xml = fences(text, 'xml')
    .filter((block) => /<artifactId>common-(?:core|collection)<\/artifactId>/.test(block))
    .flatMap((block) => [...block.matchAll(/<version>([^<]+)<\/version>/g)].map((m) => m[1]));
  // The whole version token, from a letter or digit to a letter or digit, so that a `1.0.0-SNAPSHOT` is compared
  // whole and fails, rather than pass on its `1.0.0` prefix, and a full stop or comma after it in prose is left out.
  const coordinates = [
    ...text.matchAll(/com\.soliscode:common-(?:core|collection):(?:jar:)?([0-9A-Za-z](?:[0-9A-Za-z.+-]*[0-9A-Za-z])?)/g),
  ].map((m) => m[1]);
  return [...xml, ...coordinates];
}

/** Fails unless every version the file names is the newest release, so the site never advertises an old one. */
function checkVersions(file: string, text: string): void {
  const versions = versionsIn(text);
  if (versions.length === 0) fail(`${file} names no version of the libraries`);
  const stale = versions.filter((v) => v !== release.version);
  if (stale.length > 0) {
    fail(
      `${file} names ${[...new Set(stale)].join(', ')}, not ${release.version}, the newest release in RELEASES.md. ` +
        'After a release, its version moves in the README and the user guide before the website is deployed ' +
        '(docs/design/reference/build-and-test.md, "The website").',
    );
  }
}
checkVersions('README.md', README);
checkVersions('docs/user-guide/getting-started/installation.md', INSTALLATION);

/** The README's Maven dependency (on `common-collection`), which names the newest release. */
export const dependency = fences(section('Installation'), 'xml')[0] ?? fail('README.md\'s Installation has no xml block');

/** The README's Quick start: the class and what it prints. */
export const quickStart = (() => {
  const text = section('Quick start');
  const code = fences(text, 'java')[0] ?? fail('README.md\'s Quick start has no java block');
  const output = fences(text, 'text')[0] ?? fail('README.md\'s Quick start has no text block');
  const className = code.match(/^public class (\w+)/m)?.[1] ?? fail('README.md\'s Quick start has no public class');
  return { code, output, className };
})();

/** The README's opening sentence, its one-line pitch, as Markdown. */
export const pitch = README.match(/^\*\*SolisCode Common\*\* (is .+)$/m)?.[1] ?? fail('README.md has no pitch');

/** The README's "Why SolisCode Common?" bullets: `- **Name**: text`. */
export const features = [...section('Why SolisCode Common?').matchAll(/^- \*\*(.+?)\*\*: (.+)$/gm)].map((m) => ({
  title: m[1],
  // The README's bullet goes on after a colon in lower case; on its own card, it starts a sentence.
  text: m[2].charAt(0).toUpperCase() + m[2].slice(1),
}));
if (features.length === 0) fail('README.md\'s "Why SolisCode Common?" has no "- **Name**: text" bullets');

/** The README's "**Not a good fit if** ..." paragraph, without its bold lead. */
export const notAGoodFit =
  README.match(/^\*\*Not a good fit if\*\* (.+)$/m)?.[1] ?? fail('README.md has no "Not a good fit if" paragraph');

/** The README's "**You need:** ..." line. */
export const requirements =
  README.match(/^\*\*You need:\*\* (.+)$/m)?.[1] ?? fail('README.md has no "You need:" line');

/** The paragraphs and bullets of a README section, as Markdown lines (no headings, no blank lines). */
export function sectionLines(title: string): string[] {
  return section(title)
    .split('\n')
    .map((l) => l.trim())
    .filter((l) => l !== '');
}

const escape = (s: string) =>
  s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

/**
 * One line of the README's inline Markdown (code spans, bold, italics, links) as HTML. A relative link becomes
 * the site's guide URL or its GitHub URL on main, as in the guide.
 */
export function inline(md: string): string {
  const re = /`([^`]+)`|\*\*(.+?)\*\*|\[([^\]]+)\]\(([^)\s]+)\)|\*([^*\s][^*]*)\*/g;
  let out = '';
  let at = 0;
  const text = (s: string) => {
    // Markdown this renderer does not know (an autolink, HTML, an entity, a backslash escape, _emphasis_, a link
    // with a title or a reference link) fails the build rather than show its raw syntax on the page.
    if (/[\\<&_]|\]\(|\]\[/.test(s)) fail(`README.md text the landing page cannot render: "${s}" in "${md}"`);
    return escape(s);
  };
  for (const m of md.matchAll(re)) {
    out += text(md.slice(at, m.index));
    if (m[1] !== undefined) out += `<code>${escape(m[1])}</code>`;
    else if (m[2] !== undefined) out += `<strong>${inline(m[2])}</strong>`;
    else if (m[3] !== undefined) out += `<a href="${escape(repoLink(m[4], README_PATH))}">${inline(m[3])}</a>`;
    else out += `<em>${inline(m[5])}</em>`;
    at = m.index + m[0].length;
  }
  return out + text(md.slice(at));
}

/** Inline Markdown as plain text, for a meta description. */
export function plain(md: string): string {
  return md.replace(/`([^`]+)`/g, '$1').replace(/\*\*(.+?)\*\*/g, '$1').replace(/\[([^\]]+)\]\([^)]+\)/g, '$1');
}

/**
 * The README's opening example: the java block of its introduction, before the first `## ` heading (not the Quick
 * start's). It has no paragraph after it: a heading follows.
 */
export const openingExample = (() => {
  const end = README.search(/\n## /);
  const intro = end === -1 ? README : README.slice(0, end);
  return fences(intro, 'java')[0] ?? fail('README.md has no java example before its first "## " heading');
})();

/** The README paragraph (or bullet) that starts with the given text, as Markdown. */
export function paragraph(startsWith: string): string {
  const line = README.split('\n').find((l) => l.startsWith(startsWith));
  return line ?? fail(`README.md has no paragraph starting "${startsWith}"`);
}

// The pitch reaches the page through plain(), which checks nothing: render it once so that Markdown inline() does
// not know fails the build here too.
inline(pitch);
