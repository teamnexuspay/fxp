package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxQuoteRequest;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FxQuoteRequestRepository extends JpaRepository<FxQuoteRequest, Long> {
    Optional<FxQuoteRequest> findByQuoteRequestId(String quoteRequestId);
}
