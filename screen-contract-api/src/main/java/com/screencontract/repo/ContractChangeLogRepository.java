package com.screencontract.repo;

import com.screencontract.domain.ContractChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContractChangeLogRepository extends JpaRepository<ContractChangeLog, Long> {

    List<ContractChangeLog> findByFamily_IdOrderByChangedAtDesc(Long familyId);
}
