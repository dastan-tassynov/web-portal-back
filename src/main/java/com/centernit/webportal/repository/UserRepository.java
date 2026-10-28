package com.centernit.webportal.repository;

import com.centernit.webportal.model.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByIin(String iin);

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByIinAndIdNot(String iin, Long id);

    /** Поиск для поддержки: ИИН, e-mail, телефон или часть ФИО. */
    @Query("select u from User u where u.iin = :q or lower(u.username) like lower(concat('%', :q, '%')) "
            + "or u.phoneNumber like concat('%', :q, '%') or lower(u.fullName) like lower(concat('%', :q, '%')) "
            + "order by u.id desc")
    List<User> search(@Param("q") String query, Pageable pageable);

    @Query("select u.id from User u")
    List<Long> findAllIds();
}
