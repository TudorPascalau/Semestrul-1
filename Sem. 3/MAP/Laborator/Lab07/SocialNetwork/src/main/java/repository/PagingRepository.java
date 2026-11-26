package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

/**
 * A repository that can retrieve entities one page at a time.
 * @param <ID> identifier type
 * @param <E> entity type
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {
    /**
     * Retrieves the requested page and the total number of entities.
     * @param pageable page request
     * @return an empty page with the real total if the offset is beyond the last row
     */
    Page<E> findAllOnPage(Pageable pageable);
}
