package com.ledgerflow.enrichment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exchange_rates")
public class ExchangeRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "from_currency", nullable = false, columnDefinition = "char(3)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String fromCurrency;

    @Column(name = "to_currency", nullable = false, columnDefinition = "char(3)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String toCurrency;

    @Column(nullable = false)
    private BigDecimal rate;

    @Column(name = "as_of_date", nullable = false)
    private LocalDate asOfDate;

    protected ExchangeRate() {
    }

    public BigDecimal getRate() {
        return rate;
    }

    public LocalDate getAsOfDate() {
        return asOfDate;
    }
}
