package com.soliscode.common.collection;

import java.lang.reflect.Array;
import java.util.List;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.series.ArraySeries;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@DisplayName("Tests for Series")
public class SeriesTest {

    @Test
    public void testDefaultConstructor() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThat(series).isEmpty();
    }

    @Test
    public void testCopyConstructor() {
        final ArraySeries<Integer, Double> other = new ArraySeries<>();
        other.add(0, 1.0);
        other.add(1, 2.0);
        other.add(2, 3.0);

        final ArraySeries<Integer, Double> series = new ArraySeries<>(other);
        assertThat(series).containsExactlyElementsOf(other);
    }

    @Test
    public void testcontainsKey() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThat(series.containsKey(1)).isFalse();

        series.add(1, 2.0);
        series.add(3, 4.0);

        assertThat(series.containsKey(0)).isFalse();
        assertThat(series.containsKey(1)).isTrue();
        // Exact keys only: Series#containsKey does not use the floor lookup that Series#get does.
        assertThat(series.containsKey(2)).isFalse();
        assertThat(series.containsKey(3)).isTrue();
    }

    public void testget() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        assertThat(series.get(5)).isEqualTo(2.0);

        series.add(3, 4.0);
        assertThat(series.get(1)).isEqualTo(2.0);
        assertThat(series.get(2)).isEqualTo(2.0);
        assertThat(series.get(3)).isEqualTo(4.0);
        assertThat(series.get(4)).isEqualTo(4.0);
    }

    public void testgetThrowsOnEmptySeries() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThatIllegalArgumentException().isThrownBy(() -> {
            series.get(1);
        });
    }

    public void testgetThrowsOnCoordinateBeforeStart() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        assertThatIllegalArgumentException().isThrownBy(() -> {
            series.get(0);
        });
    }

    public void testAddCoordinatePair() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(3, 4.0);
        series.add(2, 3.0);
        series.add(4, 5.0);

        assertThat(series).hasSize(4);
        assertThat(series.get(0).getKey()).isEqualTo(1);
        assertThat(series.get(0).getValue()).isEqualTo(2.0);
        assertThat(series.get(1).getKey()).isEqualTo(2);
        assertThat(series.get(1).getValue()).isEqualTo(3.0);
        assertThat(series.get(2).getKey()).isEqualTo(3);
        assertThat(series.get(2).getValue()).isEqualTo(4.0);
        assertThat(series.get(3).getKey()).isEqualTo(4);
        assertThat(series.get(3).getValue()).isEqualTo(5.0);
    }

    public void testAddPoint() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(series.newPoint(3, 4.0));
        series.add(series.newPoint(1, 2.0));
        series.add(series.newPoint(4, 5.0));
        series.add(series.newPoint(2, 3.0));
        series.add(series.newPoint(3, 4.5));

        assertThat(series).hasSize(5);
        assertThat(series.get(0).getKey()).isEqualTo(1);
        assertThat(series.get(0).getValue()).isEqualTo(2.0);
        assertThat(series.get(1).getKey()).isEqualTo(2);
        assertThat(series.get(1).getValue()).isEqualTo(3.0);
        assertThat(series.get(2).getKey()).isEqualTo(3);
        assertThat(series.get(2).getValue()).isEqualTo(4.5);
        assertThat(series.get(3).getKey()).isEqualTo(3);
        assertThat(series.get(3).getValue()).isEqualTo(4.0);
        assertThat(series.get(4).getKey()).isEqualTo(4);
        assertThat(series.get(4).getValue()).isEqualTo(5.0);
    }

    @Test
    public void testSize() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThat(series).hasSize(0);

        series.add(0, 1.0);
        assertThat(series).hasSize(1);

        series.add(1, 2.0);
        assertThat(series).hasSize(2);
    }

    @Test
    public void testIsEmpty() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThat(series.isEmpty()).isTrue();

        series.add(0, 1.0);
        assertThat(series.isEmpty()).isFalse();
    }

    @Test
    public void testClear() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(0, 1.0);
        series.add(1, 2.0);
        assertThat(series).isNotEmpty();

        series.clear();
        assertThat(series).isEmpty();
    }

    public void testContains() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThat(series.contains(series.newPoint(1, 2.0))).isFalse();

        series.add(0, 1.0);
        series.add(1, 2.0);

        assertThat(series.contains(series.newPoint(1, 0.0))).isFalse();
        assertThat(series.contains(series.newPoint(0, 1.0))).isTrue();
        assertThat(series.contains(series.newPoint(1, 2.0))).isTrue();
        assertThat(series.contains(series.newPoint(2, 3.0))).isFalse();
    }

    public void testIndexOf() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        assertThat(series.contains(series.newPoint(1, 2.0))).isFalse();

        series.add(1, 2.0);
        series.add(2, 3.0);

        assertThat(series.indexOf(series.newPoint(0, 1.0))).isEqualTo(-1);
        assertThat(series.indexOf(series.newPoint(1, 2.0))).isEqualTo(0);
        assertThat(series.indexOf(series.newPoint(2, 3.0))).isEqualTo(1);
        assertThat(series.indexOf(series.newPoint(3, 4.0))).isEqualTo(-1);
    }

    @Test
    public void testRemove() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(2, 3.0);
        series.add(3, 4.0);
        series.add(4, 5.0);
        assertThat(series).hasSize(4);

        series.remove(1);
        assertThat(series).hasSize(3);
        assertThat(series.contains(series.newPoint(2, 3.0))).isFalse();

        series.remove(0);
        assertThat(series).hasSize(2);
        assertThat(series.contains(series.newPoint(1, 2.0))).isFalse();

        series.remove(1);
        assertThat(series).hasSize(1);
        assertThat(series.contains(series.newPoint(4, 5.0))).isFalse();
    }

    public void testRemoveObject() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(2, 3.0);
        series.add(3, 4.0);
        series.add(4, 5.0);
        assertThat(series).hasSize(4);

        series.remove(series.newPoint(2, 3.0));
        assertThat(series).hasSize(3);
        assertThat(series.contains(series.newPoint(2, 3.0))).isFalse();

        series.remove(series.newPoint(1, 2.0));
        assertThat(series).hasSize(2);
        assertThat(series.contains(series.newPoint(1, 2.0))).isFalse();

        series.remove(series.newPoint(4, 5.0));
        assertThat(series).hasSize(1);
        assertThat(series.contains(series.newPoint(4, 5.0))).isFalse();
    }

    @Test
    public void testRemoveAll() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(2, 3.0);
        series.add(3, 4.0);
        series.add(4, 5.0);
        assertThat(series).hasSize(4);

        series.removeAll(List.of(
            series.newPoint(1, 2.0),
            series.newPoint(4, 5.0)
        ));
        assertThat(series).hasSize(2);
        assertThat(series.contains(series.newPoint(1, 2.0))).isFalse();
        assertThat(series.contains(series.newPoint(4, 5.0))).isFalse();
    }

    @Test
    public void testRetainAll() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(2, 3.0);
        series.add(3, 4.0);
        series.add(4, 5.0);
        assertThat(series).hasSize(4);

        series.retainAll(List.of(
                series.newPoint(1, 2.0),
                series.newPoint(4, 5.0)
        ));
        assertThat(series).hasSize(2);
        assertThat(series.contains(series.newPoint(2, 3.0))).isFalse();
        assertThat(series.contains(series.newPoint(3, 4.0))).isFalse();
    }

    @Test
    public void testToArrayOfObject() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(2, 3.0);
        series.add(3, 4.0);
        assertThat(series).hasSize(3);

        Object[] points = series.toArray();
        assertThat(points).hasSize(3);
        assertThat(points[0]).isEqualTo(series.newPoint(1, 2.0));
        assertThat(points[1]).isEqualTo(series.newPoint(2, 3.0));
        assertThat(points[2]).isEqualTo(series.newPoint(3, 4.0));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testToArrayOfPoint() {
        final ArraySeries<Integer, Double> series = new ArraySeries<>();
        series.add(1, 2.0);
        series.add(2, 3.0);
        series.add(3, 4.0);
        assertThat(series).hasSize(3);

        ArraySeries<Integer, Double>.Point[] points = (ArraySeries<Integer, Double>.Point[])
                Array.newInstance(ArraySeries.Point.class, 3);
        ArraySeries<Integer, Double>.Point[] actual = series.toArray(points);
        Assertions.assertThat(actual).hasSize(3);
        assertThat(actual[0]).isEqualTo(series.newPoint(1, 2.0));
        assertThat(actual[1]).isEqualTo(series.newPoint(2, 3.0));
        assertThat(actual[2]).isEqualTo(series.newPoint(3, 4.0));
    }

    @Test
    @DisplayName("a series built with its keys out of order is in key order (#14)")
    public void outOfOrderKeysAreSorted() {
        final ArraySeries<Integer, String> series = new ArraySeries<>();
        series.add(30, "c");
        series.add(10, "a");
        series.add(50, "e");
        series.add(20, "b");
        series.add(40, "d");
        assertThat(series.keys()).containsExactly(10, 20, 30, 40, 50);
        assertThat(series.values()).containsExactly("a", "b", "c", "d", "e");
    }
}
