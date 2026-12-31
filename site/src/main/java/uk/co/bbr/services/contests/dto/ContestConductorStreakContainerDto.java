package uk.co.bbr.services.contests.dto;

import uk.co.bbr.services.people.PersonService;
import uk.co.bbr.services.people.dao.PersonDao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class ContestConductorStreakContainerDto {
    private List<ContestConductorStreakDto> streaks = new ArrayList<>();

    public void populate(Map<String, List<Integer>> streaksConductorSlugToYear, PersonService personService) {
        for (String eachConductorSlug : streaksConductorSlugToYear.keySet()) {
            for (Integer year : streaksConductorSlugToYear.get(eachConductorSlug)) {
                ContestConductorStreakDto existingStreak = this.getStreaksForConductor(eachConductorSlug);
                if (existingStreak == null) {
                    Optional<PersonDao> person = personService.fetchBySlug(eachConductorSlug);
                    if (person.isEmpty()) {
                        continue;
                    }
                    existingStreak = new ContestConductorStreakDto(person.get().getName(), person.get().getSlug());
                    this.streaks.add(existingStreak);
                }
                existingStreak.addYear(year);
            }
        }

        this.markStreaks();
    }

    private void markStreaks() {
        for (ContestConductorStreakDto streakConductors : this.streaks) {
            for (int i=1; i< streakConductors.getYears().size(); i++) {
                int thisYear = streakConductors.getYears().get(i).getYear();
                int previousYear = streakConductors.getYears().get(i-1).getYear();

                if (thisYear == previousYear + 1) {
                    streakConductors.getYears().get(i-1).markInStreak();
                    streakConductors.getYears().get(i).markInStreak();
                } else {
                    streakConductors.getYears().get(i-1).markStreakEnd();
                }
            }
        }
    }

    private ContestConductorStreakDto getStreaksForConductor(String eachConductorSlug) {
        for (ContestConductorStreakDto streak : this.streaks) {
            if (streak.getConductorSlug().equals(eachConductorSlug)) {
                return streak;
            }
        }
        return null;
    }

    public List<ContestConductorStreakDto> getStreaks() {
        return this.streaks.stream().sorted(Comparator.comparing(ContestConductorStreakDto::getConductorName)).collect(Collectors.toList());
    }
}
