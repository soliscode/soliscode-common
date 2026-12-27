// Copyright 2025 Evan Bergstrom
// SPDX-License-Identifier: Apache-2.0

/**
 * The user guide's sidebar: its pages by id (see src/lib/guide-paths.mjs), in the order of the guide's own
 * contents (docs/user-guide/README.md and the how-to and concepts indexes). The build fails on a guide page this
 * list does not name, and on a name with no page (src/pages/guide/[...slug].astro).
 */
export const guideNav: { title: string; items: { id: string; label: string }[] }[] = [
  {
    title: 'Getting started',
    items: [
      { id: 'index', label: 'About this guide' },
      { id: 'getting-started/installation', label: 'Installation' },
      { id: 'getting-started/first-steps', label: 'First steps' },
      { id: 'getting-started/next-steps', label: 'Next steps' },
    ],
  },
  {
    title: 'How-to guides',
    items: [
      { id: 'how-to', label: 'All how-to guides' },
      { id: 'how-to/keep-a-list-sorted', label: 'Keep a list sorted' },
      { id: 'how-to/walk-a-sorted-list-range-by-range', label: 'Walk a sorted list range by range' },
      { id: 'how-to/look-up-a-value-as-of-a-key', label: 'Look up a value as of a key' },
      { id: 'how-to/read-a-series-by-position', label: 'Read a series by position' },
      { id: 'how-to/share-a-series-between-threads', label: 'Share a series between threads' },
      { id: 'how-to/map-int-keys-without-boxing', label: 'Map int keys without boxing' },
      { id: 'how-to/store-values-of-different-types-in-one-map', label: 'Store values of different types in one map' },
      { id: 'how-to/track-objects-by-identity', label: 'Track objects by identity' },
      { id: 'how-to/filter-or-map-a-collection-without-copying', label: 'Filter or map a collection without copying' },
      { id: 'how-to/make-a-sorted-list-read-only-or-synchronized', label: 'Make a sorted list read-only or synchronized' },
      { id: 'how-to/check-method-arguments', label: "Check a method's arguments" },
      { id: 'how-to/initialise-a-value-lazily', label: 'Compute a value once, on first use' },
      { id: 'how-to/write-a-builder', label: 'Write a builder' },
    ],
  },
  {
    title: 'Reference',
    items: [
      { id: 'reference/api', label: 'API reference' },
      { id: 'reference/errors', label: 'Error messages' },
    ],
  },
  {
    title: 'Concepts',
    items: [
      { id: 'concepts', label: 'Overview' },
      { id: 'concepts/sorted-lists', label: 'Sorted lists' },
      { id: 'concepts/series', label: 'Series' },
      { id: 'concepts/concurrent-series', label: 'Concurrent series' },
      { id: 'concepts/int-object-maps', label: 'Maps keyed by int' },
      { id: 'concepts/typed-maps', label: 'Typed maps' },
      { id: 'concepts/bidirectional-maps', label: 'Bidirectional maps' },
      { id: 'concepts/multimaps', label: 'Multimaps' },
      { id: 'concepts/identity-sets', label: 'Identity sets' },
      { id: 'concepts/views', label: 'Views' },
      { id: 'concepts/collection-utilities', label: 'Collection utilities' },
      { id: 'concepts/preconditions', label: 'Preconditions' },
      { id: 'concepts/lazy-initialisation', label: 'Lazy initialisation' },
      { id: 'concepts/builders', label: 'Builders' },
      { id: 'concepts/mutable-holders', label: 'Mutable holders' },
    ],
  },
  {
    title: 'Help',
    items: [
      { id: 'troubleshooting', label: 'Troubleshooting and FAQ' },
      { id: 'upgrading', label: 'Upgrading' },
      { id: 'glossary', label: 'Glossary' },
    ],
  },
];
