package uk.co.bbr.services.events.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import uk.co.bbr.services.events.dao.ContestResultAwardDao;

import java.util.List;

public interface ContestResultAwardRepository extends JpaRepository<ContestResultAwardDao, Long> {

    @Query("SELECT a FROM ContestResultAwardDao a WHERE a.contestResult.id = ?1")
    List<ContestResultAwardDao> fetchForResult(Long resultId);

    @Query("SELECT DISTINCT a FROM ContestResultAwardDao a WHERE a.contestResult.contestEvent.id = ?1")
    List<ContestResultAwardDao> fetchForEvent(Long eventId);

}
