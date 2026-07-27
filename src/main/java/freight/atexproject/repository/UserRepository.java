package freight.atexproject.repository;


import freight.atexproject.entity.User;
import freight.atexproject.enums.Role;
import freight.atexproject.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Page<User> findByRole(Role role, Pageable pageable);

    Page<User> findByStatus(UserStatus status, Pageable pageable);

    List<User> findAllByRole(Role role);



    @Query("""
        SELECT u FROM User u
        WHERE (:role IS NULL OR u.role = :role)
        AND (:status IS NULL OR u.status = :status)
        AND (
            :search IS NULL OR
            LOWER(u.email)     LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
            OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
            OR LOWER(u.lastName)  LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
        )
        ORDER BY u.createdAt DESC
        """)
    Page<User> findAllWithFilters(
            @Param("role") Role role,
            @Param("status") UserStatus status,
            @Param("search") String search,
            Pageable pageable
    );







    long countByRole(Role role);

}