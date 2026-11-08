package com.soliscode.common.collection.proxy;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.soliscode.common.collection.list.SortedList;
import com.soliscode.common.collection.series.Series;

/// This class proxies an original [Series] and passes all of the method calls through to it. Classes that extend it
/// only need to implement the methods where the behavior differs from the original series.
///
/// @param <K> the type of the keys
/// @param <V> the type of the values
public class SeriesProxy<K,V> extends SortedListProxy<Series.Point<K,V>> implements Series<K,V>{

    private final Series<K,V> series;

    /// Creates a proxy that passes all methods called through to the original series.
    ///
    /// @param seriesArg the original series being proxied
    public SeriesProxy(final Series<K, V> seriesArg) {
        super(seriesArg);
        this.series = seriesArg;
    }

    /// Returns the original series being proxied.
    ///
    /// @return the original series being proxied
    @Override
    public Series<K,V> origin() {
        return series;
    }

    @Override
    public @Nullable V get(final K key) {
        return series.get(key);
    }

    @Override
    public K getKey(final int index) {
        return series.getKey(index);
    }

    @Override
    public V getValue(final int index) {
        return series.getValue(index);
    }

    @Override
    public int indexOfKey(final K key) {
        return series.indexOfKey(key);
    }

    @Override
    public boolean add(final K key, final V value) {
        return series.add(key, value);
    }

    @Override
    public @Nullable V removeKey(final K key) {
        return series.removeKey(key);
    }

    @Override
    public boolean removeKeys(final Collection<K> keys) {
        return series.removeKeys(keys);
    }

    @Override
    public boolean retainKeys(final Collection<K> keys) {
        return series.retainKeys(keys);
    }

    @Override
    public boolean containsKey(final K key) {
        return series.containsKey(key);
    }

    @Override
    public @Nullable Point<K, V> lowerPoint(final K key) {
        return series.lowerPoint(key);
    }

    @Override
    public @Nullable K lowerKey(final K key) {
        return series.lowerKey(key);
    }

    @Override
    public int lowerKeyIndex(final K key) {
        return series.lowerKeyIndex(key);
    }

    @Override
    public @Nullable Point<K, V> higherPoint(final K key) {
        return series.higherPoint(key);
    }

    @Override
    public @Nullable K higherKey(final K key) {
        return series.higherKey(key);
    }

    @Override
    public int higherKeyIndex(final K key) {
        return series.higherKeyIndex(key);
    }

    @Override
    public @Nullable Point<K, V> floorPoint(final K key) {
        return series.floorPoint(key);
    }

    @Override
    public @Nullable K floorKey(final K key) {
        return series.floorKey(key);
    }

    @Override
    public int floorKeyIndex(final K key) {
        return series.floorKeyIndex(key);
    }

    @Override
    public @Nullable Point<K, V> ceilingPoint(final K key) {
        return series.ceilingPoint(key);
    }

    @Override
    public @Nullable K ceilingKey(final K key) {
        return series.ceilingKey(key);
    }

    @Override
    public int ceilingKeyIndex(final K key) {
        return series.ceilingKeyIndex(key);
    }

    @Override
    public Series<K, V> subSeries(final int fromIndex, final int toIndex) {
        return series.subSeries(fromIndex, toIndex);
    }

    @Override
    public Series<K, V> subSeries(final K fromKey, final K toKey) {
        return series.subSeries(fromKey, toKey);
    }

    @Override
    public Series<K, V> subSeries(final K fromKey, final boolean fromInclusive,
                                           final K toKey, final boolean toInclusive) {
        return series.subSeries(fromKey, fromInclusive, toKey, toInclusive);
    }

    @Override
    public Series<K, V> headSeries(final K fromKey) {
        return series.headSeries(fromKey);
    }

    @Override
    public Series<K, V> headSeries(final K fromKey, final boolean inclusive) {
        return series.headSeries(fromKey, inclusive);
    }

    @Override
    public Series<K, V> tailSeries(final K toKey) {
        return series.tailSeries(toKey);
    }

    @Override
    public Series<K, V> tailSeries(final K toKey, final boolean inclusive) {
        return series.tailSeries(toKey, inclusive);
    }

    @Override
    public SortedList<K> keys() {
        return series.keys();
    }

    @Override
    public List<V> values() {
        return series.values();
    }

    @Override
    public Comparator<? super K> keyComparator() {
        return series.keyComparator();
    }
}
