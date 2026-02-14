package com.ecommerce.users.Repository;

import com.ecommerce.users.Entity.Otp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface OtpRepository extends JpaRepository<Otp, Long> {

    @Transactional(readOnly = true)
    @Query(value = "select * from commerce_authentication.e_otp o where o.email = :email order by o.created_date desc limit 1", nativeQuery = true)
    Optional<Otp> findTopByEmailOrderByCreatedAtDesc(String email);
}
