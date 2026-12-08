package com.intellidispatch.analysis;

import java.util.Comparator;
import java.util.List;

/**
 * Interface for Stage 6c top-K urgent notification selection (Unit II).
 */
public interface TopKAlgorithm<T> {

    String name();

    List<T> selectTopK(List<T> items, int k, Comparator<? super T> highestPriorityFirst);
}
