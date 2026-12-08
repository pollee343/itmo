package ru.itmo.serv1.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigInteger;

@Embeddable
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Location {
    @Column(name = "location_x", columnDefinition = "numeric")
    private BigInteger x;

    @Column(name = "location_y", columnDefinition = "numeric")
    private BigInteger y;

    @Column(name = "location_name", columnDefinition = "text")
    private String name;
}
