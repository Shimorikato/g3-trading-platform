package com.cmt.trading.refdata.repository;

import com.cmt.trading.refdata.entity.CustomerMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerMasterRepository extends JpaRepository<CustomerMaster, String> {

    List<CustomerMaster> findByActiveTrue();

    List<CustomerMaster> findByCustomerType(String customerType);
}
