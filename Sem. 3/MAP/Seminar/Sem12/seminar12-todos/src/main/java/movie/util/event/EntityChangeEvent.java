package movie.util.event;

/**
 * An entity was added, updated or deleted.
 * One generic class for all the entities: EntityChangeEvent&lt;Movie&gt;, EntityChangeEvent&lt;Screening&gt;.
 *
 * @param <E> - type of the changed entity
 */
public class EntityChangeEvent<E> implements Event {
    private final EntityChangeEventType type;
    private final E data;
    private final E oldData;

    /**
     * @param type - what happened
     * @param data - the entity after the change (for DELETE: the deleted entity)
     */
    public EntityChangeEvent(EntityChangeEventType type, E data) {
        this(type, data, null);
    }

    /**
     * @param type    - what happened
     * @param data    - the entity after the change
     * @param oldData - the entity before the change (for UPDATE)
     */
    public EntityChangeEvent(EntityChangeEventType type, E data, E oldData) {
        this.type = type;
        this.data = data;
        this.oldData = oldData;
    }

    public EntityChangeEventType getType() {
        return type;
    }

    public E getData() {
        return data;
    }

    public E getOldData() {
        return oldData;
    }
}
