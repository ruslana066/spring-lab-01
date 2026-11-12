
package kz.iitu.springlab.repository;

import kz.iitu.springlab.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {
}

