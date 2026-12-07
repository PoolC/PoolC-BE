package org.poolc.api.gamification.repository;

import org.poolc.api.gamification.domain.CardPackTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CardPackTransactionRepository extends JpaRepository<CardPackTransaction, Long> {
    @Query("select coalesce(sum(t.amount), 0) from CardPackTransaction t where t.member.UUID = :memberUuid")
    long getBalance(@Param("memberUuid") String memberUuid);
}
