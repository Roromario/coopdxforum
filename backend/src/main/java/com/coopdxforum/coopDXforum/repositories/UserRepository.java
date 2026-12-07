package com.coopdxforum.coopDXforum.repositories;

import com.coopdxforum.coopDXforum.models.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByMailAddressIgnoreCase(String mailAddress);

    boolean existsByNickname(String nickname);

    boolean existsByMailAddressIgnoreCase(String mailAddress);

    boolean existsByNicknameAndIdNot(String nickname, Integer id);

    boolean existsByMailAddressIgnoreCaseAndIdNot(String mailAddress, Integer id);
}