package com.screencontract.repo;

import com.screencontract.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    List<Member> findByFamily_Id(Long familyId);

    Optional<Member> findByOpenid(String openid);
}
