package com.cdran.repository;

import com.cdran.model.entity.TreatmentPrescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TreatmentPrescriptionRepository extends JpaRepository<TreatmentPrescription, Long> {

    Optional<TreatmentPrescription> findByDiseaseCaseId(Long diseaseCaseId);

    @Query("select p from TreatmentPrescription p "
            + "join fetch p.diseaseCase c "
            + "join fetch c.farmer "
            + "where lower(p.diseaseName) = lower(:diseaseName) and p.confirmedAt >= :since")
    List<TreatmentPrescription> findConfirmedCasesForDiseaseSince(
            @Param("diseaseName") String diseaseName,
            @Param("since") LocalDateTime since);
}
