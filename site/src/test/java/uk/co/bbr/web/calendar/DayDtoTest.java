package uk.co.bbr.web.calendar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.co.bbr.services.contests.dao.ContestDao;
import uk.co.bbr.services.contests.dao.ContestTypeDao;
import uk.co.bbr.services.events.dao.ContestEventDao;
import uk.co.bbr.services.events.types.ContestEventDateResolution;
import uk.co.bbr.services.venues.dao.VenueDao;
import uk.co.bbr.web.calendar.dto.DayDto;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DayDtoTest {

    private DayDto dayDto;

    @BeforeEach
    void setUp() {
        dayDto = new DayDto();
        dayDto.setDay(LocalDate.of(2024, 6, 15));
    }

    @Test
    void testAddEventAddsEvent() {
        ContestEventDao event = createEvent(1L);
        dayDto.addEvent(event);

        assertEquals(1, dayDto.getEvents().size());
    }

    @Test
    void testAddEventDeDuplicatesByEventId() {
        ContestEventDao event1 = createEvent(1L);
        ContestEventDao event2 = createEvent(1L);

        dayDto.addEvent(event1);
        dayDto.addEvent(event2);

        assertEquals(1, dayDto.getEvents().size());
    }

    @Test
    void testAddEventAllowsDifferentEvents() {
        ContestEventDao event1 = createEvent(1L);
        ContestEventDao event2 = createEvent(2L);

        dayDto.addEvent(event1);
        dayDto.addEvent(event2);

        assertEquals(2, dayDto.getEvents().size());
    }

    @Test
    void testAddEventHandlesNullIdsWithoutException() {
        ContestEventDao eventWithId = createEvent(1L);
        ContestEventDao eventWithNullId = createEvent(null);

        dayDto.addEvent(eventWithId);
        dayDto.addEvent(eventWithNullId);

        assertEquals(2, dayDto.getEvents().size());
    }

    @Test
    void testAddEventDeDuplicatesNullIds() {
        ContestEventDao event1 = createEvent(null);
        ContestEventDao event2 = createEvent(null);

        dayDto.addEvent(event1);
        dayDto.addEvent(event2);

        assertEquals(1, dayDto.getEvents().size());
    }

    private ContestEventDao createEvent(Long id) {
        ContestEventDao event = new ContestEventDao();
        event.setId(id);
        event.setName("Test Event");
        event.setEventDate(LocalDate.of(2024, 6, 15));
        event.setEventDateResolution(ContestEventDateResolution.EXACT_DATE);

        ContestDao contest = new ContestDao();
        contest.setId(1L);
        contest.setSlug("test-contest");
        contest.setName("Test Contest");
        contest.setContestGroup(null);
        event.setContest(contest);

        ContestTypeDao contestType = new ContestTypeDao();
        contestType.setId(1L);
        event.setContestType(contestType);

        event.setOwner("test");
        event.setComplete(false);
        event.setNoContest(false);

        VenueDao venue = new VenueDao();
        venue.setId(1L);
        venue.setSlug("test-venue");
        venue.setName("Test Venue");
        event.setVenue(venue);

        return event;
    }
}
