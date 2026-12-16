package movie.repository;

import movie.domain.Entity;
import movie.util.Page;
import movie.util.Pageable;
import movie.util.Sort;

public interface PagingRepository<ID , E extends Entity<ID>> extends Repository<ID, E> {

    Page<E> findAllOnPage(Pageable pageable);

    Page<E> findAllOnPage(Pageable pageable, Sort sort);
}
