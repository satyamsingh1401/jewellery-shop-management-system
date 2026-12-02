package com.myhourly.jewellery.customer.repository;

import com.myhourly.jewellery.customer.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    List<Customer> findByActiveTrue();

    List<Customer> findByActiveFalse();
}