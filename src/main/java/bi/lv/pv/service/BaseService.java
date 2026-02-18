package bi.lv.pv.service;

import bi.lv.pv.model.BaseEntity;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public class BaseService<E extends BaseEntity,
        R extends PagingAndSortingRepository<E, Long> & JpaSpecificationExecutor<E> & CrudRepository<E, Long>> {

    @Autowired
    protected R repository;

    protected final Class<E> baseClass;

    protected interface SearchMapping<E> extends Function<String, Specification<E>> { }
    protected final ImmutableMap<String, SearchMapping<E>> searchMap;

    protected BaseService(final Class<E> baseClass, ImmutableMap<String, SearchMapping<E>> searchMap){
        super();
        this.baseClass = baseClass;
        this.searchMap = searchMap;
    }

    protected static <T> Specification<T> searchToSpec(final ImmutableMap<String, SearchMapping<T>> mapping,
                                                       final Map<String, String> search){
        return search.entrySet().stream()
                .filter(term -> !Strings.isNullOrEmpty(term.getValue()))
                .map(term -> Optional.ofNullable(mapping.get(term.getKey()))
                        .orElseThrow(() -> new RuntimeException("Unrecognized search parameter: " + term.getKey()))
                        .apply(term.getValue()))
                .reduce(Specification.<T>where(null), Specification::and);
    }

    protected Specification<E> searchToSpec(final Map<String, String> search) {
        return searchToSpec(searchMap, search);
    }

    @Transactional(readOnly = true)
    public E get(final Long id) {
        return getOptional(id)
                .orElseThrow(() -> new EntityNotFoundException(String.format("%s with id=%d not found", baseClass.getName(), id)));
    }

    @Transactional(readOnly = true)
    public Optional<E> getOptional(final Long id) {
        return repository.findById(id);
    }

    @Transactional
    public void update(final Long id, final E entity) {
        repository.save(entity);
    }

    @Transactional
    public void save(final E entity) {
        repository.save(entity);
    }
}
