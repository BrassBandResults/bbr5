package uk.co.bbr.web.events;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import uk.co.bbr.services.events.ContestEventService;
import uk.co.bbr.services.events.ResultService;
import uk.co.bbr.services.events.dao.ContestEventDao;
import uk.co.bbr.services.events.dao.ContestResultAwardDao;
import uk.co.bbr.services.events.dao.ContestResultAwardTypeDao;
import uk.co.bbr.services.events.dao.ContestResultDao;
import uk.co.bbr.services.events.repo.ContestResultAwardTypeRepository;
import uk.co.bbr.services.framework.NotFoundException;
import uk.co.bbr.web.Tools;
import uk.co.bbr.web.events.forms.AddResultAwardForm;
import uk.co.bbr.web.security.annotations.IsBbrMember;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class EditResultAwardsController {

    private final ContestEventService contestEventService;
    private final ResultService resultService;
    private final ContestResultAwardTypeRepository contestResultAwardTypeRepository;

    @IsBbrMember
    @GetMapping("/contests/{contestSlug:[\\-_a-z\\d]{2,}}/{contestEventDate:\\d{4}-\\d{2}-\\d{2}}/result/{resultId:\\d+}/edit-awards")
    public String editResultAwards(Model model, @PathVariable String contestSlug, @PathVariable String contestEventDate, @PathVariable Long resultId) {
        LocalDate eventDate = Tools.parseEventDate(contestEventDate);
        Optional<ContestEventDao> contestEvent = this.contestEventService.fetchEvent(contestSlug, eventDate);

        if (contestEvent.isEmpty()) {
            throw NotFoundException.eventNotFound(contestSlug, contestEventDate);
        }

        Optional<ContestResultDao> result = this.resultService.fetchById(resultId);
        if (result.isEmpty()) {
            throw NotFoundException.resultNotFoundById(resultId);
        }

        AddResultAwardForm editForm = new AddResultAwardForm();

        List<ContestResultAwardDao> resultAwards = this.resultService.listResultAwards(result.get());
        List<ContestResultAwardTypeDao> awardTypes = this.contestResultAwardTypeRepository.findAll();

        model.addAttribute("ContestEvent", contestEvent.get());
        model.addAttribute("ContestResult", result.get());
        model.addAttribute("Form", editForm);
        model.addAttribute("Awards", resultAwards);
        model.addAttribute("AwardTypes", awardTypes);

        return "events/edit-result-awards";
    }

    @IsBbrMember
    @PostMapping("/contests/{contestSlug:[\\-_a-z\\d]{2,}}/{contestEventDate:\\d{4}-\\d{2}-\\d{2}}/result/{resultId:\\d+}/edit-awards")
    public String editResultAwardsAdd(Model model, @Valid @ModelAttribute("Form") AddResultAwardForm submittedForm, BindingResult bindingResult, @PathVariable String contestSlug, @PathVariable String contestEventDate, @PathVariable Long resultId) {
        LocalDate eventDate = Tools.parseEventDate(contestEventDate);
        Optional<ContestEventDao> contestEvent = this.contestEventService.fetchEvent(contestSlug, eventDate);

        if (contestEvent.isEmpty()) {
            throw NotFoundException.eventNotFound(contestSlug, contestEventDate);
        }

        Optional<ContestResultDao> result = this.resultService.fetchById(resultId);
        if (result.isEmpty()) {
            throw NotFoundException.resultNotFoundById(resultId);
        }

        submittedForm.validate(bindingResult);

        if (bindingResult.hasErrors()) {
            List<ContestResultAwardDao> resultAwards = this.resultService.listResultAwards(result.get());
            List<ContestResultAwardTypeDao> awardTypes = this.contestResultAwardTypeRepository.findAll();

            model.addAttribute("ContestEvent", contestEvent.get());
            model.addAttribute("ContestResult", result.get());
            model.addAttribute("Awards", resultAwards);
            model.addAttribute("AwardTypes", awardTypes);
            return "events/edit-result-awards";
        }

        Long awardTypeId;
        try {
            awardTypeId = Long.valueOf(submittedForm.getAwardTypeId().trim());
        } catch (NumberFormatException e) {
            awardTypeId = null;
        }

        Optional<ContestResultAwardTypeDao> awardType = awardTypeId != null ? this.contestResultAwardTypeRepository.findById(awardTypeId) : Optional.empty();
        if (awardType.isEmpty()) {
            List<ContestResultAwardDao> resultAwards = this.resultService.listResultAwards(result.get());
            List<ContestResultAwardTypeDao> awardTypes = this.contestResultAwardTypeRepository.findAll();

            model.addAttribute("ContestEvent", contestEvent.get());
            model.addAttribute("ContestResult", result.get());
            model.addAttribute("Awards", resultAwards);
            model.addAttribute("AwardTypes", awardTypes);
            return "events/edit-result-awards";
        }

        String description = submittedForm.getDescription();
        if (description != null && description.trim().isEmpty()) {
            description = null;
        }
        this.resultService.addAwardToResult(result.get(), awardType.get(), description);

        return "redirect:/contests/{contestSlug}/{contestEventDate}/result/{resultId}/edit-awards";
    }

    @IsBbrMember
    @GetMapping("/contests/{contestSlug:[\\-_a-z\\d]{2,}}/{contestEventDate:\\d{4}-\\d{2}-\\d{2}}/result/{resultId:\\d+}/award/{resultAwardId:\\d+}/delete")
    public String removeResultAward(@PathVariable String contestSlug, @PathVariable String contestEventDate, @PathVariable Long resultId, @PathVariable Long resultAwardId) {
        LocalDate eventDate = Tools.parseEventDate(contestEventDate);
        Optional<ContestEventDao> contestEvent = this.contestEventService.fetchEvent(contestSlug, eventDate);
        if (contestEvent.isEmpty()) {
            throw NotFoundException.eventNotFound(contestSlug, contestEventDate);
        }

        Optional<ContestResultDao> result = this.resultService.fetchById(resultId);
        if (result.isEmpty()) {
            throw NotFoundException.resultNotFoundById(resultId);
        }

        Optional<ContestResultAwardDao> award = this.resultService.fetchResultAwardById(result.get(), resultAwardId);
        if (award.isEmpty()) {
            throw NotFoundException.resultAwardNotFoundById();
        }

        this.resultService.removeAward(contestEvent.get(), result.get(), award.get());

        return "redirect:/contests/{contestSlug}/{contestEventDate}/result/{resultId}/edit-awards";
    }
}
