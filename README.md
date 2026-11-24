# SolisCode Common

[![Licence: Apache-2.0](https://img.shields.io/badge/licence-Apache--2.0-blue)](LICENSE.txt)
[![API reference: Javadoc](https://img.shields.io/badge/API%20reference-Javadoc-informational)](https://soliscode.gitlab.io/soliscode-common/latest/)

**SolisCode Common** is two Java libraries, `common-collection` and `common-core`, that add the collections the JDK does not have (sorted lists, series, maps keyed by `int`, typed maps, identity sets and views), with the small building blocks they share.

```java
SortedList<Integer> prices = new SortedArrayList<>();
prices.add(105);
prices.add(98);
prices.add(110);
prices.add(101);
System.out.println(prices);                 // [98, 101, 105, 110]
System.out.println(prices.floor(104));      // 101
System.out.println(prices.tailList(101));   // [101, 105, 110]
```

## Why SolisCode Common?

- **Lists that stay sorted**: a `SortedArrayList` puts each element where it belongs, and answers `floor`, `ceiling`, `headList` and `tailList` by binary search.
- **Series**: a `Series` is a `NavigableMap` you can also read by position, and ask for the value "as of" a key; `CopyOnWriteSeries` and `ReadWriteLockedSeries` are safe to share between threads.
- **Collections the JDK lacks**: maps keyed by primitive `int`s, typed maps whose keys carry their value's type, bidirectional maps, multimaps and identity sets.
- **Views, not copies**: `Views` filters, maps, reverses, locks or makes read-only a collection without copying it.
- **The `java.util` interfaces**: each collection implements the JDK interface it resembles, and its Javadoc says where it departs from that interface's contract (an `IdentitySet` compares by `==`, as `IdentityHashMap` does). The series, the maps keyed by `int`, and views of each kind (filtered, mapped, reversed, locked and null-preventing) are tested against soliscode-test's contract tests.

**Not a good fit if** you need a library from Maven Central or a stable API: before 1.0.0 the releases are built from their tags and installed locally, and public API may change between releases, each change recorded in [RELEASES.md](RELEASES.md).

## Installation

**You need:** Java 25 and Maven 3.9 or later, on macOS or Linux.

Before 1.0.0, no SolisCode release is deployed to a remote repository. You build it from its tag and install it into your local Maven repository, after the SolisCode parent it builds on. The [Installation guide](docs/user-guide/getting-started/installation.md) gives the steps. Then add it to your POM:

```xml
<dependency>
  <groupId>com.soliscode</groupId>
  <artifactId>common-collection</artifactId>
  <version>0.1.5</version>
</dependency>
```

`common-collection` brings `common-core` with it. For the building blocks alone (`Preconditions`, `Predicates`, `Initializer`, the builders, the mutable holders), add `com.soliscode:common-core:0.1.5` instead.

## Quick start

```java
import com.soliscode.common.collection.series.ParallelArraySeries;
import com.soliscode.common.collection.series.Series;
import java.time.LocalDate;

public class QuickStart {
    public static void main(String[] args) {
        Series<LocalDate, Double> rate = new ParallelArraySeries<>();
        rate.put(LocalDate.of(2026, 1, 1), 3.10);
        rate.put(LocalDate.of(2026, 4, 1), 3.25);
        rate.put(LocalDate.of(2026, 7, 1), 3.40);

        System.out.println(rate.valueAsOf(LocalDate.of(2026, 5, 15)));
        System.out.println(rate.keyAt(0) + " to " + rate.lastKey());
    }
}
```

It prints:

```text
3.25
2026-01-01 to 2026-07-01
```

Next: work through the [First steps tutorial](docs/user-guide/getting-started/first-steps.md).

## Documentation

| Guide | For |
|---|---|
| [User guide](docs/user-guide/README.md) | Installing and using SolisCode Common |
| [API reference](https://soliscode.gitlab.io/soliscode-common/latest/) | The Javadoc of every public class and method, for the newest release. While the project is private, only its members can read it |
| [Developer guide](docs/developer-guide/README.md) | Building from source, how the code is laid out, contributing |
| [Releases](RELEASES.md) | What changed in each release |

## Contributing

Start with [CONTRIBUTING.md](CONTRIBUTING.md). Every outside contribution needs a signed [contributor licence agreement](CLA.md).

## Getting help

- **Questions, bug reports and feature requests:** [open an issue](https://gitlab.com/soliscode/soliscode-common/-/issues). There is no forum or chat.
- **Security problems:** don't describe them in a public issue. Open a [confidential issue](docs/developer-guide/maintainers/security.md) instead.

## Licence

SolisCode Common is licensed under the [Apache License 2.0](LICENSE.txt) (`Apache-2.0`). See [NOTICE](NOTICE) for the copyright notice.

## See also

- [Documentation home](docs/README.md)
- [Upgrading](docs/user-guide/upgrading.md)
