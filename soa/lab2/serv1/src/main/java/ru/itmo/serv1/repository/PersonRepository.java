package ru.itmo.serv1.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ServiceUnavailableException;
import org.hibernate.Session;
import ru.itmo.serv1.config.HibernateConfig;
import ru.itmo.serv1.model.Person;

import java.math.BigInteger;
import java.util.List;
import java.util.function.Function;

public class PersonRepository implements AutoCloseable {
    private final HibernateConfig config;

    public PersonRepository() {
        this(new HibernateConfig());
    }

    public PersonRepository(HibernateConfig config) {
        this.config = config;
    }

    private <T> T transaction(Function<Session, T> operation) {
        try {
            return config.sessionFactory().fromTransaction(operation);
        } catch (PersistenceException e) {
            throw new ServiceUnavailableException("Database is unavailable", 30L, e);
        }
    }

    public Person create(Person person) {
        return transaction(session -> {
            session.persist(person);
            return person;
        });
    }

    public Person get(BigInteger id) {
        long key = key(id);
        return transaction(session -> find(session, key, false));
    }

    public Person update(BigInteger id, Person replacement) {
        long key = key(id);
        return transaction(session -> {
            Person person = find(session, key, true);
            person.replaceWith(replacement);
            return person;
        });
    }

    public void delete(BigInteger id) {
        long key = key(id);
        transaction(session -> {
            session.remove(find(session, key, true));
            return null;
        });
    }

    public List<Person> findAll() {
        return transaction(session -> session.createSelectionQuery(
                        "from Person order by id", Person.class)
                .getResultList());
    }

    private Person find(Session session, long id, boolean lock) {
        Person person = lock
                ? session.find(Person.class, id, LockModeType.PESSIMISTIC_WRITE)
                : session.find(Person.class, id);
        if (person == null) throw missing(BigInteger.valueOf(id));
        return person;
    }

    private long key(BigInteger id) {
        try {
            return id.longValueExact();
        } catch (ArithmeticException e) {
            throw missing(id);
        }
    }

    private NotFoundException missing(BigInteger id) {
        return new NotFoundException("OBJECT_NOT_FOUND:" + id);
    }

    @Override
    public void close() {
        config.close();
    }
}
