package hanu.fit.se2.repository;


import hanu.fit.se2.model.User.Role;
import hanu.fit.se2.constant.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName roleName);
}
