package com.soliscode.common.collection.series;

import java.time.LocalDate;
import java.time.Period;

/**
 * A list of Dates with associated values. The list will be maintained in sorted date order as new points are added.
 * When retrieving values by date, the series will return the value for the date point with the date requested if it
 * exists, or the value from the latest point before the date requested. The series will not return values before the
 * first date in the series.
 *
 * @param <T> The data type for the date series (i.e. {@code Double}, etc.).
 * @author evanbergstrom
 * @since 1.0.0
 */
public class DateSeries<T> extends ArraySeries<LocalDate, T> {

    /**
     * Constructs an empty {@code DateSeries}.
     */
    public DateSeries() {
        super();
    }

    /**
     * Constructs a copy of the {@code DateSeries} provided as an arguments.
     * @param other The date series object to be copied.
     */
    public DateSeries(final DateSeries<T> other) {
        super(other);
    }

    /**
     * Returns a view of the portion of this series from the date {@code from} (inclusive) to the date
     * {@code from} plus {@code interval} (exclusive).
     *
     * @param from the first date of the view (inclusive)
     * @param interval the length of the view; its end date (exclusive) is {@code from} plus this period
     * @return a view of the specified range within this series
     */
    public DateSeries<T> subSeries(final LocalDate from, final Period interval) {
        return (DateSeries<T>) subSeries(from, from.plus(interval));
    }
}
