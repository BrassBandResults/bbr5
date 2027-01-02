package uk.co.bbr.services.events.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import uk.co.bbr.services.events.dao.ContestResultAwardTypeDao;

public interface ContestResultAwardTypeRepository extends JpaRepository<ContestResultAwardTypeDao, Long> {

}
