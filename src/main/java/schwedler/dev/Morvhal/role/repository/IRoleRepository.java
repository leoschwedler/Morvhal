package schwedler.dev.Morvhal.role.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import schwedler.dev.Morvhal.role.domain.Role;

@Repository
public interface IRoleRepository extends JpaRepository<Role, Long> {
}
