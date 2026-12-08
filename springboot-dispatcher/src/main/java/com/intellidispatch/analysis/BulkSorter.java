package com.intellidispatch.analysis;

import java.util.Comparator;
import java.util.List;

/**
 * Interface for Stage 6a bulk backlog ordering algorithms (Unit II).
 */
public interface BulkSorter<T> {

    String name();

    List<T> sort(List<T> items, Comparator<? super T> comparator);
}
