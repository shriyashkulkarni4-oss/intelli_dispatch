package com.intellidispatch.analysis;

import java.util.Comparator;
import java.util.List;

/**
 * Interface for Stage 6b priority inversion counting (Unit II).
 * Counts pairs {@code (i, j)} with {@code i < j} where item {@code i} has lower priority
 * than item {@code j} (i.e. {@code comparator.compare(items[i], items[j]) > 0}).
 */
public interface InversionCountStrategy<T> {

    String name();

    long countInversions(List<T> arrivalOrderedItems, Comparator<? super T> highestPriorityFirst);
}
