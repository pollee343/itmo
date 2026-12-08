package ru.itmo.serv1.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.MultivaluedMap;
import ru.itmo.serv1.model.Person;
import ru.itmo.serv1.model.PersonPage;
import ru.itmo.serv1.repository.PersonRepository;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@AllArgsConstructor
public class PersonService {
    private final PersonRepository repository;

    @Transactional
    public Person create(Person person) {
        return repository.saveAndFlush(person);
    }

    public Person get(BigInteger id) {
        return repository.findById(key(id)).orElseThrow(() -> missing(id));
    }

    @Transactional
    public Person update(BigInteger id, Person replacement) {
        Person person = repository.findById(key(id)).orElseThrow(() -> missing(id));
        person.replaceWith(replacement);
        return repository.saveAndFlush(person);
    }

    @Transactional
    public void delete(BigInteger id) {
        Person person = repository.findById(key(id)).orElseThrow(() -> missing(id));
        repository.delete(person);
    }

    public Person maxWeight() {
        return repository.findAllByOrderByIdAsc().stream()
                .filter(person -> person.getWeight() != null)
                .max(Comparator.comparing(Person::getWeight))
                .orElseThrow(() -> new NotFoundException("MAX_WEIGHT_OBJECT_NOT_FOUND"));
    }

    public long countBirthday(String birthday) {
        LocalDate boundary = (LocalDate) PersonValidation.filter("birthday", birthday);
        if (boundary == null) throw PersonValidation.bad("birthday must be a date");
        return repository.findAllByOrderByIdAsc().stream()
                .filter(person -> person.getBirthday() != null && person.getBirthday().isAfter(boundary))
                .count();
    }

    public PersonPage list(MultivaluedMap<String, String> query, String substring) {
        int limit = pageNumber(query.getFirst("limit"), 20, 1, 100);
        BigInteger offset = BigInteger.ZERO;
        try {
            if (query.containsKey("offset")) offset = new BigInteger(query.getFirst("offset"));
            if (offset.signum() < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            throw PersonValidation.bad("offset must be a nonnegative integer");
        }
        Map<String, Object> filters = new LinkedHashMap<>();
        List<String> sorts = new ArrayList<>();
        if (substring == null) {
            for (String field : PersonValidation.FIELDS) {
                if (query.containsKey(field)) filters.put(field, PersonValidation.filter(field, query.getFirst(field)));
            }
            if (query.containsKey("sort")) sorts.addAll(query.get("sort"));
            for (String sort : sorts) {
                String[] parts = sort.split(",", -1);
                if (parts.length != 2 || !PersonValidation.FIELDS.contains(parts[0]) || !(parts[1].equals("asc") || parts[1].equals("desc")))
                    throw PersonValidation.bad("Invalid sort: " + sort);
            }
        }
        List<Person> items = new ArrayList<>();
        for (Person person : repository.findAllByOrderByIdAsc()) {
            boolean matches = substring == null || person.getName().contains(substring);
            for (Map.Entry<String, Object> filter : filters.entrySet()) {
                if (compare(value(person, filter.getKey()), filter.getValue()) != 0) matches = false;
            }
            if (matches) items.add(person);
        }
        items.sort((left, right) -> {
            for (String sort : sorts) {
                String[] parts = sort.split(",");
                int order = compare(value(left, parts[0]), value(right, parts[0]));
                if (order != 0) return parts[1].equals("asc") ? order : -order;
            }
            return 0;
        });
        int start = offset.min(BigInteger.valueOf(items.size()))
                .intValue();
        int end = (int) Math.min((long) start + limit, items.size());
        return new PersonPage(items.subList(start, end),
                end < items.size() ? BigInteger.valueOf(end) : null);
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

    private int pageNumber(String value, int fallback, int min, int max) {
        if (value == null) return fallback;
        try {
            int number = Integer.parseInt(value);
            if (number < min || number > max) throw new NumberFormatException();
            return number;
        } catch (NumberFormatException e) {
            throw PersonValidation.bad("limit must be an integer from 1 to 100");
        }
    }

    private Object value(Person person, String field) {
        return switch (field) {
            case "id" -> BigDecimal.valueOf(person.getId());
            case "name" -> person.getName();
            case "coordinatesX" -> person.getCoordinates().getX();
            case "coordinatesY" -> decimal(person.getCoordinates().getY());
            case "creationDate" -> person.getCreationDate().toInstant();
            case "height" -> decimal(person.getHeight());
            case "birthday" -> person.getBirthday();
            case "weight" -> decimal(person.getWeight());
            case "nationality" -> person.getNationality().name();
            case "hairColor" -> person.getHairColor().name();
            case "eyeColor" -> person.getEyeColor().name();
            case "locationX" -> person.getLocation() == null ? null : decimal(person.getLocation().getX());
            case "locationY" -> person.getLocation() == null ? null : decimal(person.getLocation().getY());
            case "locationName" -> person.getLocation() == null ? null : person.getLocation().getName();
            default -> throw PersonValidation.bad("Unknown field: " + field);
        };
    }

    private BigDecimal decimal(BigInteger value) {
        return value == null ? null : new BigDecimal(value);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private int compare(Object left, Object right) {
        if (left == null) return right == null ? 0 : -1;
        if (right == null) return 1;
        return ((Comparable) left).compareTo(right);
    }
}
