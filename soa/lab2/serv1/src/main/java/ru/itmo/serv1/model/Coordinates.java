package ru.itmo.serv1.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.BigInteger;

@Embeddable
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Coordinates {
    @Column(name = "coordinates_x", nullable = false, columnDefinition = "numeric")
    private BigDecimal x;

    @Column(name = "coordinates_y", nullable = false, columnDefinition = "numeric")
    private BigInteger y;
}
