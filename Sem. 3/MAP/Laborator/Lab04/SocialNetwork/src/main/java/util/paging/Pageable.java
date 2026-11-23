package util.paging;

/**
 * Describes a zero-based page request.
 * @param pageNumber zero-based page index
 * @param pageSize maximum number of elements per page
 */
public record Pageable(int pageNumber, int pageSize) {
    /**
     * Validates the page request.
     * @throws IllegalArgumentException if the page index is negative or the size is nonpositive
     */
    public Pageable {
        if (pageNumber < 0 || pageSize <= 0) {
            throw new IllegalArgumentException(
                    "Page number must be >= 0 and page size must be > 0.");
        }
    }

    /**
     * @return the number of elements to skip
     */
    public long offset() {
        return (long) pageNumber * pageSize;
    }
}
