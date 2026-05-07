package com.screencontract.repo;

import com.screencontract.domain.FamilyContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FamilyContractRepository extends JpaRepository<FamilyContract, Long> {
    Optional<FamilyContract> findByFamily_Id(Long familyId);
}
