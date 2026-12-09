package com.cdran.repository;

import com.cdran.model.entity.FieldVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

/** Data access for field officer verdicts (Feature 20). */
public interface FieldVerificationRepository extends JpaRepository<FieldVerification, Long> {

    boolean existsByDiseaseCaseId(Long caseId);

    /** Ids of every case that already has a verdict, so the queue can skip them with one query. */
    @Query("select v.diseaseCase.id from FieldVerification v")
    Set<Long> findVerifiedCaseIds();

    /** The officer's own history, newest first. Case and crop are fetched for the list page. */
    @Query("select v from FieldVerification v join fetch v.diseaseCase c join fetch c.crop "
            + "where v.officer.phone = :phone order by v.verifiedAt desc")
    List<FieldVerification> findByOfficerPhone(@Param("phone") String phone);
}
