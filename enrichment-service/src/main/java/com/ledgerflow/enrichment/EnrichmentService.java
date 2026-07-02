package com.ledgerflow.enrichment;

import com.ledgerflow.common.event.TransactionEnrichedEvent;
import com.ledgerflow.common.event.TransactionValidEvent;
import com.ledgerflow.enrichment.domain.Account;
import com.ledgerflow.enrichment.domain.ExchangeRate;
import com.ledgerflow.enrichment.repository.AccountRepository;
import com.ledgerflow.enrichment.repository.ExchangeRateRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrichmentService {

    private final AccountRepository accountRepository;
    private final ExchangeRateRepository exchangeRateRepository;

    public EnrichmentService(AccountRepository accountRepository, ExchangeRateRepository exchangeRateRepository) {
        this.accountRepository = accountRepository;
        this.exchangeRateRepository = exchangeRateRepository;
    }

    @Transactional(readOnly = true)
    public TransactionEnrichedEvent enrich(TransactionValidEvent valid) {
        Account account = accountRepository.findByAccountNumber(valid.accountNumber())
                .orElseThrow(() -> new ReferenceDataNotFoundException(
                        "No account found for accountNumber " + valid.accountNumber()));

        BigDecimal amountUsd = toUsd(valid.amount(), valid.currency());

        return TransactionEnrichedEvent.of(
                valid.transactionId(),
                account.getId(),
                account.getAccountNumber(),
                valid.amount(),
                valid.currency(),
                amountUsd,
                valid.counterpartyAccountNumber(),
                valid.transactionDate()
        );
    }

    private BigDecimal toUsd(BigDecimal amount, String currency) {
        if ("USD".equals(currency)) {
            return amount.setScale(2, RoundingMode.HALF_UP);
        }
        ExchangeRate rate = exchangeRateRepository
                .findFirstByFromCurrencyAndToCurrencyOrderByAsOfDateDesc(currency, "USD")
                .orElseThrow(() -> new ReferenceDataNotFoundException(
                        "No exchange rate found for " + currency + " -> USD"));
        return amount.multiply(rate.getRate()).setScale(2, RoundingMode.HALF_UP);
    }
}
