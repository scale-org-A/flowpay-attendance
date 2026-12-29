package com.flowpay.flowpay.atendimento.domain.team;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

@Entity
@Table(name = "teams")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, unique = true, length = 30)
    private TeamCode code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    protected Team() {
        // Required by JPA.
    }

    public Team(TeamCode code, String name) {
        this.code = Objects.requireNonNull(code, "code must not be null");
        this.name = requireText(name, "name");
    }

    public Long getId() {
        return id;
    }

    public TeamCode getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }
}
