# Lazy initialisation

**In brief:** an `Initializer<T>` computes a value the first time it is asked for, keeps it, and returns the same value to every later caller, on any thread. It is the double-checked locking idiom, written once and correctly.

## What it is

`com.soliscode.common.core.util.Initializer<T>` is made with a `Supplier<T>`. Its `get()`:

- on the first call that succeeds, calls the supplier, keeps its result and returns it;
- on every later call, returns the kept value, with one `volatile` read and no lock;
- while another thread is computing the value, waits for it, rather than computing it again.

```mermaid
sequenceDiagram
    participant A as Thread A
    participant B as Thread B
    participant I as Initializer
    A->>I: get()
    I->>I: no value yet, lock, call the supplier
    B->>I: get()
    Note over B,I: B waits for the lock
    I-->>A: the value
    I-->>B: the same value, without calling the supplier
```

What the supplier throws reaches the caller unchanged, and nothing is kept: the next `get()` calls the supplier again. A supplier that returns `null` is refused with `NullPointerException`, and the next `get()` tries again. A supplier that calls `get()` on its own initializer gets `IllegalStateException`.

## Why it works this way

A field computed on first use, and shared between threads, is easy to get wrong: without a lock two threads compute it twice; with a lock on every read, every reader pays for it; with double-checked locking, a field that is not `volatile` can publish a half-built object. An `Initializer` holds the right pattern once.

It keeps no failure, so that a value whose computation fails for a moment (a resource not yet ready) can be computed on a later call. It keeps no `null`, so that "not yet computed" and "computed" cannot be mistaken for each other. For a value that may be absent, make the type an `Optional<T>`.

## How it relates to other concepts

- **[Concurrent series](concurrent-series.md):** a value built once and then shared, such as a curve, is often both lazily made and a `CopyOnWriteSeries`.

## Common misconceptions

- **"A failed computation is cached."** It is not: the next `get()` calls the supplier again.
- **"The supplier may run on several threads at once."** It runs on one thread at a time, under the initializer's lock.

## See also

- How-to: [How to compute a value once, on first use](../how-to/initialise-a-value-lazily.md)
- Reference: [Error reference](../reference/errors.md#nullpointerexception-the-supplier-returned-null)
