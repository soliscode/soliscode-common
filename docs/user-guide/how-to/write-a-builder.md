# How to write a builder

**Goal:** a builder for an immutable class, on `common-core`'s `Builder` interface: fluent setters, a check of the fields, a builder from an existing object, and a nested builder for its parts.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.1, before the library was on Central), with `common-core` on the class path
- The class to build, with the fields it needs and the ones that are optional

## Steps

1. Write the class to build, immutable, with a constructor that takes the builder. Make it `Buildable` if callers should be able to change a copy of it, and give it a static `create()` to start from nothing: `Buildable`'s `builder()` is an instance method, a builder set to an existing object's fields.

   ```java
   import com.soliscode.common.core.builder.Buildable;
   import com.soliscode.common.core.builder.Builder;
   import com.soliscode.common.core.builder.IncompleteBuilderException;
   import com.soliscode.common.core.builder.InvalidBuilderException;
   import com.soliscode.common.core.builder.NestedAdder;
   import com.soliscode.common.core.builder.NestedBuilder;
   import java.util.ArrayList;
   import java.util.List;

   public final class Order implements Buildable<Order.OrderBuilder, Order> {
       private final String symbol;
       private final int quantity;
       private final List<Leg> legs;

       private Order(final OrderBuilder b) {
           this.symbol = b.symbol;
           this.quantity = b.quantity;
           this.legs = List.copyOf(b.legs);
       }

       public static OrderBuilder create() {
           return new OrderBuilder();
       }

       @Override
       public OrderBuilder builder() {
           OrderBuilder b = new OrderBuilder().symbol(symbol).quantity(quantity);
           b.legs.addAll(legs);
           return b;
       }

       @Override
       public String toString() {
           return symbol + " x" + quantity + " " + legs;
       }

       public record Leg(String venue, int quantity) { }
   ```

2. Write the builder as a nested class that implements `Builder<OrderBuilder, Order>`. Each setter returns `self()`. `validate()` checks the fields and throws `IncompleteBuilderException` or `InvalidBuilderException`; `build()` validates, then makes a new object each time it is called.

   ```java
       public static final class OrderBuilder implements Builder<OrderBuilder, Order> {
           private String symbol;
           private int quantity;
           private final List<Leg> legs = new ArrayList<>();

           public OrderBuilder symbol(final String value) {
               this.symbol = value;
               return self();
           }

           public OrderBuilder quantity(final int value) {
               this.quantity = value;
               return self();
           }

           public LegBuilder leg() {
               return new LegBuilder(new NestedAdder<>(this, legs::add));
           }

           @Override
           public OrderBuilder self() {
               return this;
           }

           @Override
           public OrderBuilder validate() {
               if (symbol == null) {
                   throw new IncompleteBuilderException("symbol is not set");
               }
               if (quantity <= 0) {
                   throw new InvalidBuilderException("quantity: " + quantity + " must be positive");
               }
               return self();
           }

           @Override
           public Order build() {
               validate();
               return new Order(this);
           }
       }
   ```

3. For a part built inline, extend `NestedBuilder<parent builder, this builder, part>`. Its `done()` builds the part, gives it to the parent through the `NestedAdder`, and returns the parent builder, so that the chain goes on.

   ```java
       public static final class LegBuilder extends NestedBuilder<OrderBuilder, LegBuilder, Leg> {
           private String venue;
           private int quantity;

           LegBuilder(final NestedAdder<OrderBuilder, Leg> adder) {
               super(adder);
           }

           public LegBuilder venue(final String value) {
               this.venue = value;
               return self();
           }

           public LegBuilder quantity(final int value) {
               this.quantity = value;
               return self();
           }

           @Override
           public LegBuilder self() {
               return this;
           }

           @Override
           public Leg build() {
               return new Leg(venue, quantity);
           }
       }
   }
   ```

   > **Note:** the setters return `self()` rather than `this` so that a builder that extends this one keeps its own type through the chain.

## Check that it worked

Build an order, change a copy of it, and see a refused one:

```java
Order order = Order.create()
        .symbol("ABC")
        .quantity(100)
        .leg().venue("XNYS").quantity(60).done()
        .leg().venue("XNAS").quantity(40).done()
        .build();
Order bigger = order.builder().quantity(200).build();
System.out.println(order);    // ABC x100 [Leg[venue=XNYS, quantity=60], Leg[venue=XNAS, quantity=40]]
System.out.println(bigger);   // ABC x200 [Leg[venue=XNYS, quantity=60], Leg[venue=XNAS, quantity=40]]
try {
    Order.create().symbol("ABC").build();
} catch (InvalidBuilderException e) {
    System.out.println(e.getMessage());   // quantity: 0 must be positive
}
```

## See also

- [API reference](../reference/api.md)
- [Builders](../concepts/builders.md)
