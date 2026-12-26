package com.cdran.repository;

import com.cdran.model.entity.AdvisoryRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdvisoryRuleRepository extends JpaRepository<AdvisoryRule, Long> {

    @Query("SELECT a FROM AdvisoryRule a WHERE a.cropType = :crop " +
           "AND a.growthStage = :stage " +
           "AND (:season IS NULL OR a.season IS NULL OR a.season = :season) " +
           "AND (a.region IS NULL OR a.region = :region) " +
           "ORDER BY a.priority DESC")
    List<AdvisoryRule> findMatchingRules(
            @Param("crop") String crop,
            @Param("stage") String stage,
            @Param("season") String season,
            @Param("region") String region
    );
}