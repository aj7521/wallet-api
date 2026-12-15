package com.example.wallet.repository;
import com.example.wallet.entity.Account; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import jakarta.persistence.LockModeType; import java.util.*;
public interface AccountRepository extends JpaRepository<Account,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select a from Account a where a.id in :ids order by a.id") List<Account> lockAll(@Param("ids") Collection<Long> ids);
}
