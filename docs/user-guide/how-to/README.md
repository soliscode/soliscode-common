# How-to guides

These guides assume you have finished [First steps](../getting-started/first-steps.md) and want to do a specific task.

## Keep data in order

- [How to keep a list sorted as you add to it](keep-a-list-sorted.md): a `SortedArrayList`, its neighbours and its ranges
- [How to walk a sorted list range by range](walk-a-sorted-list-range-by-range.md): consecutive ranges in one pass, with `ListCursor`

## Work with values that change over time

- [How to look up a value as of a key](look-up-a-value-as-of-a-key.md): `valueAsOf` on a series
- [How to read a series by position](read-a-series-by-position.md): indexes, neighbours and ranges by index
- [How to share a series between threads](share-a-series-between-threads.md): `CopyOnWriteSeries` or `ReadWriteLockedSeries`, and snapshots

## Look objects up

- [How to map `int` keys to objects without boxing](map-int-keys-without-boxing.md): `ConcurrentIntObjectArrayMap`
- [How to store values of different types in one map](store-values-of-different-types-in-one-map.md): typed keys, and no casts
- [How to track objects by identity](track-objects-by-identity.md): an `IdentitySet`

## Present a collection differently

- [How to filter or map a collection without copying it](filter-or-map-a-collection-without-copying.md): the filtered and mapped views, and `Views.builder`
- [How to make a sorted list read-only or synchronized](make-a-sorted-list-read-only-or-synchronized.md): the unmodifiable and synchronized views

## Write sturdier classes

- [How to check a method's arguments](check-method-arguments.md): `Preconditions`
- [How to compute a value once, on first use](initialise-a-value-lazily.md): `Initializer`
- [How to write a builder](write-a-builder.md): `Builder`, `Buildable` and `NestedBuilder`

## Can't find your task?

Check [Troubleshooting and FAQ](../troubleshooting.md), or ask in an [issue](https://gitlab.com/soliscode/soliscode-common/-/issues).

## See also

- [Concepts](../concepts/README.md)
- [API reference](../reference/api.md)
