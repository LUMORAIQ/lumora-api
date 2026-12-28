package com.lumora.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "kpi_targets",
        uniqueConstraints = @UniqueConstraint(columnNames = {"company_id", "period"}))
@Getter
@Setter
public class KpiTarget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "company_id")
    private Company company;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal revenueGoal;
}
