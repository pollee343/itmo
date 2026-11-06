package ru.itmo.serv1.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.TimeZoneStorage;
import org.hibernate.annotations.TimeZoneStorageType;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "serv1_persons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Person {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "text")
    private String name;

    @Embedded
    private Coordinates coordinates;

    @TimeZoneStorage(TimeZoneStorageType.NATIVE)
    @Column(name = "creation_date", nullable = false, updatable = false,
            columnDefinition = "timestamp(6) with time zone")
    private OffsetDateTime creationDate;

    @Column(nullable = false, columnDefinition = "numeric")
    private BigInteger height;

    private LocalDate birthday;

    @Column(columnDefinition = "numeric")
    private BigInteger weight;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32, columnDefinition = "varchar(32)")
    private Country nationality;

    @Enumerated(EnumType.STRING)
    @Column(name = "hair_color", nullable = false, length = 32, columnDefinition = "varchar(32)")
    private Color hairColor;

    @Enumerated(EnumType.STRING)
    @Column(name = "eye_color", nullable = false, length = 32, columnDefinition = "varchar(32)")
    private Color eyeColor;

    @Embedded
    private Location location;

    public Person(String name, Coordinates coordinates, BigInteger height, LocalDate birthday,
                  BigInteger weight, Country nationality, Color hairColor, Color eyeColor, Location location) {
        this.name = name;
        this.coordinates = coordinates;
        this.height = height;
        this.birthday = birthday;
        this.weight = weight;
        this.nationality = nationality;
        this.hairColor = hairColor;
        this.eyeColor = eyeColor;
        this.location = location;
    }

    @PrePersist
    protected void initializeCreationDate() {
        creationDate = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }

    public void replaceWith(Person replacement) {
        name = replacement.name;
        coordinates = replacement.coordinates;
        height = replacement.height;
        birthday = replacement.birthday;
        weight = replacement.weight;
        nationality = replacement.nationality;
        hairColor = replacement.hairColor;
        eyeColor = replacement.eyeColor;
        location = replacement.location;
    }
}
