package com.cdran.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import com.cdran.model.entity.Farm;
import com.cdran.model.entity.Farmer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FarmRepository extends JpaRepository<Farm, Long> {

    /** Crops are loaded together with the farms, because the page is rendered after the transaction ends. */
    @EntityGraph(attributePaths = "currentCrops")
    List<Farm> findByFarmer(Farmer farmer);
}
