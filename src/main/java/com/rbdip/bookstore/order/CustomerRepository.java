package com.rbdip.bookstore.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO customers (first_name, last_name, address, phone)
            VALUES (?1, ?2, ?3, ?4)
            ON CONFLICT (first_name, last_name, address, phone) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(String firstName, String lastName, String address, String phone);

    Customer findByFirstNameAndLastNameAndAddressAndPhone(
            String firstName, String lastName, String address, String phone);

    default Customer getOrCreate(String fullName, String address, String phone) {
        int separator = fullName.indexOf(' ');
        boolean hasLastName = separator > 0 && separator < fullName.length() - 1;
        String firstName = hasLastName ? fullName.substring(0, separator) : fullName;
        String lastName = hasLastName ? fullName.substring(separator + 1) : "";
        insertIfAbsent(firstName, lastName, address, phone);
        return findByFirstNameAndLastNameAndAddressAndPhone(firstName, lastName, address, phone);
    }
}
