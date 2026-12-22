package com.rbdip.bookstore.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO customers (full_name, address, phone)
            VALUES (?1, ?2, ?3)
            ON CONFLICT (full_name, address, phone) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(String fullName, String address, String phone);

    Customer findByFullNameAndAddressAndPhone(String fullName, String address, String phone);

    default Customer getOrCreate(String fullName, String address, String phone) {
        insertIfAbsent(fullName, address, phone);
        return findByFullNameAndAddressAndPhone(fullName, address, phone);
    }
}
