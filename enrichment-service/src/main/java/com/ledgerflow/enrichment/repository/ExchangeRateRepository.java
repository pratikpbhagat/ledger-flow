package com.ledgerflow.enrichment.repository;

import com.ledgerflow.enrichment.domain.ExchangeRate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    Optional<ExchangeRate> findFirstByFromCurrencyAndToCurrencyOrderByAsOfDateDesc(String fromCurrency, String toCurrency);
}
