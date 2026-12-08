package ru.itmo.serv1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.serv1.model.Person;

import java.util.List;

public interface PersonRepository extends JpaRepository<Person, Long> {
    List<Person> findAllByOrderByIdAsc();
}
