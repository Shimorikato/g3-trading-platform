package com.cmt.trading.refdata.repository;

import com.cmt.trading.refdata.entity.SecurityMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SecurityMasterRepository extends JpaRepository<SecurityMaster, String> {

    List<SecurityMaster> findByUnderlyingSymbol(String underlyingSymbol);

    List<SecurityMaster> findBySecurityType(String securityType);

    List<SecurityMaster> findByActiveTrue();

    List<SecurityMaster> findByExchange(String exchange);
}
