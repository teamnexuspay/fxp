package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxQuote;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FxQuoteRepository extends JpaRepository<FxQuote, Long> {
    Optional<FxQuote> findByQuoteId(String quoteId);
    List<FxQuote> findByQuoteRequestId(String quoteRequestId);
}
