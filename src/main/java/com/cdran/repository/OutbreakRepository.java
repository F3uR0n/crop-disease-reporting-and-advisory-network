package com.cdran.repository;

import com.cdran.model.entity.Outbreak;
import com.cdran.model.enums.OutbreakStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutbreakRepository extends JpaRepository<Outbreak, Long> {

    List<Outbreak> findByDiseaseNameIgnoreCaseAndStatus(String diseaseName, OutbreakStatus status);

    List<Outbreak> findByStatusOrderByCreatedAtDesc(OutbreakStatus status);
}
