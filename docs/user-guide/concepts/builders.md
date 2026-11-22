# Builders

**In brief:** `Builder<B, C>` is the interface of the builder pattern: a mutable object you set fields on, fluently, and then `build()` into an object of class `C`. `Buildable` gives an object a builder of its own fields, and `NestedBuilder` builds a part of an object inline, inside its parent's builder.

## What it is

The types are in `com.soliscode.common.core.builder`:

- **`Builder<B, C>`**, where `B` is the builder's own class and `C` the class it builds:
  - `build()` makes a `C`, and may be called again: each call makes a new object from the builder's current fields, and does not change the builder.
  - `self()` returns the builder as a `B`. Each setter returns `self()`, not `this`, so that a subclass of a builder keeps its own type through a chain of calls.
  - `validate()` checks the fields before `build()`, and returns `self()`. Its default checks nothing; a builder whose fields can be checked early overrides it.
  - `copy()` returns a copy of the builder; its default throws `UnsupportedOperationException`.
- **`Buildable<B, C>`**, for an object that can give a builder set to its own fields: `builder()`. To change one field of an immutable object, `object.builder().price(101).build()`.
- **`IncompleteBuilderException`** (a field that must be set is not) and **`InvalidBuilderException`** (a field's value is invalid), both unchecked, for `build()` and `validate()` to throw.
- **`NestedBuilder<P, B, C>`** and **`NestedAdder<P, C>`**, for a builder of a part, inside the builder of the whole: `done()` builds the part, hands it to the parent builder through the adder, and returns the parent, so that the chain goes on.

```mermaid
flowchart LR
    O["Order.create()"] --> S["symbol, quantity"]
    S --> L["leg()"]
    L --> NB[NestedBuilder of a Leg]
    NB --> D["done()"]
    D -->|adds the leg, returns| OB[the Order builder]
    OB --> B["build()"]
    B --> R[an Order]
```

`Views.builder(...)` is a `Builder` too: it builds a view of a collection, one wrapper at a time ([Views](views.md)).

## Why it works this way

A constructor with many parameters, several of them optional, is hard to call and harder to read: `new Order("ABC", 100, null, null, true)`. A builder names each field at the call, lets you leave out the optional ones, and still gives an immutable object at the end.

`self()` is there for builders that extend each other. If `PricedOrderBuilder extends OrderBuilder`, a setter of `OrderBuilder` that returned `this` would return an `OrderBuilder`, and the chain could not go on to `PricedOrderBuilder`'s setters. Returning `self()`, typed `B`, keeps the most derived type.

`validate()` lets a builder that is made in one place and used in another fail where it is made: a builder kept in a configuration, to make objects later, is checked when the configuration is read, not when the first object is built.

## How it relates to other concepts

- **[Preconditions](preconditions.md):** the checks `build()` and `validate()` make.
- **[Views](views.md):** `Views.builder` chains views as a builder.

## Common misconceptions

- **"`build()` can be called only once."** It can be called again, and each call makes a new object from the current fields.
- **"`validate()` checks the fields by default."** Its default checks nothing; override it.

## See also

- How-to: [How to write a builder](../how-to/write-a-builder.md)
- Reference: [API reference](../reference/api.md), the package `com.soliscode.common.core.builder`
