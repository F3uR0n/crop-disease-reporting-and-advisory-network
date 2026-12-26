package com.cdran.repository;

import com.cdran.model.entity.CaseFollowUp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CaseFollowUpRepository extends JpaRepository<CaseFollowUp, Long> {

    long countByReviewedAtIsNull();

    @Query("select f from CaseFollowUp f "
            + "join fetch f.diseaseCase c "
            + "join fetch c.farmer "
            + "join fetch c.crop "
            + "left join fetch f.reviewedBy "
            + "where c.id = :caseId order by f.createdAt desc")
    List<CaseFollowUp> findByCaseIdWithDetails(@Param("caseId") Long caseId);

    @Query("select f from CaseFollowUp f "
            + "join fetch f.diseaseCase c "
            + "join fetch c.farmer "
            + "join fetch c.crop "
            + "left join fetch f.reviewedBy "
            + "order by f.createdAt desc")
    List<CaseFollowUp> findAllWithDetails();
}
