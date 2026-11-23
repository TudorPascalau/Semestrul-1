package util.paging;

import java.util.List;

/**
 * A page of results together with the total size of the result set.
 * @param elementsOnPage elements returned for this page
 * @param totalNumberOfElements number of matching elements across all pages
 * @param <E> element type
 */
public record Page<E>(List<E> elementsOnPage, long totalNumberOfElements) {}
