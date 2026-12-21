# How to keep a list sorted as you add to it

**Goal:** a list that stays in order whatever order you add to it, which you can ask for a value's neighbours and for a range of values.

## Before you start

- SolisCode Common 1.0.0 or later, from Maven Central (the feature came in 0.1.3, before the library was on Central), with `common-collection` on the class path
- Elements that are `Comparable`, or a `Comparator` for them

## Steps

1. Make a `SortedArrayList`: with no argument for the elements' natural order, or with a comparator. Declare it as a `SortedList`, the interface.

   ```java
   import com.soliscode.common.collection.Compare;
   import com.soliscode.common.collection.list.SortedArrayList;
   import com.soliscode.common.collection.list.SortedList;

   SortedList<Integer> scores = new SortedArrayList<>();
   SortedList<String> byLength = new SortedArrayList<>(Compare.naturalOrderBy(String::length));
   ```

2. Add elements with `add` or `addAll`, in any order. Each goes where it belongs. To start from a collection you have, pass it to the constructor, which sorts it once.

   ```java
   scores.addAll(java.util.List.of(72, 95, 64, 88, 95));
   byLength.add("banana");
   byLength.add("fig");
   byLength.add("cherry");
   SortedList<Integer> copy = new SortedArrayList<>(java.util.List.of(3, 1, 2));
   ```

   > **Note:** the list holds no `null`. `add(null)` throws `NullPointerException("element")`, and `addAll` of a collection that holds one throws `NullPointerException("c contains a null element")` and adds nothing ([Error reference](../reference/errors.md#nullpointerexception-c-contains-a-null-element)).

3. Ask the list what its order makes easy: the neighbours of a value, the range at or above it, and its position.

   ```java
   Integer passMark = scores.ceiling(70);            // the least score at or above 70
   Integer below = scores.lower(70);                 // the greatest score below 70
   SortedList<Integer> passed = scores.tailList(70); // a view of the scores from 70 on
   int where = scores.search(90);                    // -(insertion point) - 1, since 90 is absent
   ```

   > **Note:** on a `SortedList<Integer>`, `subList(70, 90)` with `int` arguments is `List.subList` by index. For values, use `subList(70, true, 90, false)`.

## Check that it worked

The list prints in order, duplicates kept, and the answers follow from it:

```java
System.out.println(scores);              // [64, 72, 88, 95, 95]
System.out.println(byLength);            // [fig, banana, cherry]
System.out.println(copy);                // [1, 2, 3]
System.out.println(passMark + " " + below + " " + passed + " " + where);   // 72 64 [72, 88, 95, 95] -4
```

## Troubleshooting

| Symptom | Fix |
|---|---|
| `ClassCastException` from `add`, once the list holds an element | The elements are not `Comparable`: pass a comparator to the constructor |
| Two elements that are not `equals` are treated as one by `contains` or `remove` | The list compares by its comparator: elements it ranks equal are equal to it. Order by enough fields to tell them apart |
| A sub-list throws `ConcurrentModificationException` | A view by index stops after the list changes: make a new one, or use `headList`, `tailList` or `subList(from, to)` by value, which follow the list ([Troubleshooting](../troubleshooting.md#a-sub-list-throws-concurrentmodificationexception-after-the-list-changed)) |

## See also

- [API reference](../reference/api.md)
- [Sorted lists](../concepts/sorted-lists.md)
