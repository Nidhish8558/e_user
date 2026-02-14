package com.ecommerce.users.Repository;

import com.ecommerce.users.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @Query(value = "select count(*)>0 from commerce_authentication.e_user eu where eu.email = :email", nativeQuery = true)
    Boolean CheckIdValidUser(String email);

    @Transactional(readOnly = true)
    User findByEmail(String email);
}
