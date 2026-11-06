package ru.itmo.serv1.model;

import java.math.BigInteger;
import java.util.List;

public record PersonPage(List<Person> items, BigInteger nextOffset) {
    public PersonPage {
        items = List.copyOf(items);
    }
}
