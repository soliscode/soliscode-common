# SolisCode Collection Library User Guide
Version 1.0
by Evan Bergstrom

## Introduction

### Downloading
You can pull the collection library from the Maven repositories:
```xml
<dependency>
  <groupId>com.soliscode</groupId>
  <artifactId>common-collection</artifactId>
  <version>0.1-SNAPSHOT</version>
</dependency>
```

## Collection Classes
The SolisCode Collection Library provides classes and interfaces that are complimentary to those provided in
the `java.util` package. 

### Interfaces
| name                    | Description                                                                                     | 
|:------------------------|:------------------------------------------------------------------------------------------------|
| Sorted                  | An interface used as a tag to indicate the elements are maintained in a sorted order.           |
| SortedList              | Interface for lists that maintain a sorted ordering for their elements.                         |
| Series                  | A `NavigableMap` of points, one per key, also read by position, with an as-of lookup (`valueAsOf`) |
| ConcurrentSeries        | A `Series` and a `ConcurrentNavigableMap`: atomic compound operations, weakly consistent iterators, `snapshot()` |
| TypedMap                | An interface for a map of key-value pair that allows type-safe access to heterogeneous values.  |
| TypedNavigableMap       | An interface for a type-safe NavigableMap with heterogeneous values.                            |
| TypedSequencedMap       | An interface for a type-safe SequencedMap with heterogeneous values.                            |
| TypedSortedMap          | An interface for a type-safe SortedMap with heterogeneous values.                               |

### Collections
| name                     | Description                                                                 |
|:-------------------------|:----------------------------------------------------------------------------|
| SortedArrayList          | A sorted list of elements that uses an array for storage                    |
| ParallelArraySeries, SegmentedArraySeries | Series stored in parallel arrays, or in segments of arrays |
| CopyOnWriteSeries, ReadWriteLockedSeries | `ConcurrentSeries`, safe to share between threads: immutable states published to readers that take no lock, or a segmented series behind a read-write lock |
| IdentitySet              | A set that checks for element equality based upon object identity           |
| TypedHashMap             | A type-safe map of heterogeneous values that uses a hash table for storage  |
| TypedTreeMap             | A type-safe map of heterogeneous values that uses a binary tree for storage |

## Views

## Utilities