package uk.co.bbr.web.tags;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import uk.co.bbr.services.contests.ContestService;
import uk.co.bbr.services.contests.dao.ContestDao;
import uk.co.bbr.services.framework.NotFoundException;
import uk.co.bbr.services.framework.ValidationException;
import uk.co.bbr.services.groups.ContestGroupService;
import uk.co.bbr.services.groups.dao.ContestGroupDao;
import uk.co.bbr.services.tags.ContestTagService;
import uk.co.bbr.services.tags.dao.ContestTagDao;
import uk.co.bbr.services.tags.dto.ContestTagDetailsDto;
import uk.co.bbr.web.security.annotations.IsBbrMember;
import uk.co.bbr.web.security.annotations.IsBbrSuperuser;
import uk.co.bbr.web.tags.forms.ContestTagManageForm;
import uk.co.bbr.web.tags.forms.TagEditForm;

import jakarta.validation.Valid;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class ContestTagsController {

    private final ContestTagService contestTagService;
    private final ContestService contestService;
    private final ContestGroupService contestGroupService;

    @GetMapping("/tags/{slug:[\\-_a-z\\d]{2,}}")
    public String showSpecificContestTag(Model model, @PathVariable("slug") String slug) {
        ContestTagDetailsDto tagDetails = this.contestTagService.fetchDetailsBySlug(slug);

        model.addAttribute("ContestTag", tagDetails);
        return "tags/tag";
    }

    @IsBbrMember
    @GetMapping("/tags/{slug:[\\-_a-z\\d]{2,}}/delete")
    public String deleteContestTag(@PathVariable("slug") String slug) {
        Optional<ContestTagDao> tag = this.contestTagService.fetchBySlug(slug);
        if (tag.isEmpty()) {
            throw NotFoundException.tagNotFoundBySlug(slug);
        }

        this.contestTagService.deleteTag(tag.get());

        return "redirect:/tags/ALL";
    }

    @IsBbrSuperuser
    @GetMapping("/tags/{slug:[\\-_a-z\\d]{2,}}/edit")
    public String editTagForm(Model model, @PathVariable("slug") String slug) {
        Optional<ContestTagDao> tag = this.contestTagService.fetchBySlug(slug);
        if (tag.isEmpty()) {
            throw NotFoundException.tagNotFoundBySlug(slug);
        }

        model.addAttribute("Tag", tag.get());
        model.addAttribute("TagForm", new TagEditForm(tag.get()));

        return "tags/edit";
    }

    @IsBbrSuperuser
    @PostMapping("/tags/{slug:[\\-_a-z\\d]{2,}}/edit")
    public String editTagSave(Model model, @Valid @ModelAttribute("TagForm") TagEditForm submittedTag, BindingResult bindingResult, @PathVariable("slug") String slug) {
        Optional<ContestTagDao> tag = this.contestTagService.fetchBySlug(slug);
        if (tag.isEmpty()) {
            throw NotFoundException.tagNotFoundBySlug(slug);
        }

        submittedTag.validate(bindingResult);

        if (bindingResult.hasErrors()) {
            model.addAttribute("Tag", tag.get());
            return "tags/edit";
        }

        try {
            ContestTagDao updatedTag = this.contestTagService.updateTag(tag.get(), submittedTag.getName());
            return "redirect:/tags/" + updatedTag.getSlug();
        } catch (ValidationException validationException) {
            bindingResult.addError(new ObjectError("name", validationException.getMessage()));
            model.addAttribute("Tag", tag.get());
            return "tags/edit";
        }
    }

    @IsBbrSuperuser
    @GetMapping("/contests/{contestSlug:[\\-_a-z\\d]{2,}}/tags")
    public String manageContestTags(Model model, @PathVariable("contestSlug") String contestSlug) {
        Optional<ContestDao> contest = this.contestService.fetchBySlug(contestSlug);
        if (contest.isEmpty()) {
            throw NotFoundException.contestNotFoundBySlug(contestSlug);
        }

        model.addAttribute("Contest", contest.get());
        model.addAttribute("Form", new ContestTagManageForm());
        model.addAttribute("AllTags", this.contestTagService.listTagsStartingWith("ALL"));
        return "tags/contest-manage";
    }

    @IsBbrSuperuser
    @PostMapping("/contests/{contestSlug:[\\-_a-z\\d]{2,}}/tags")
    public String saveContestTags(Model model, @Valid @ModelAttribute("Form") ContestTagManageForm form, BindingResult bindingResult, @PathVariable("contestSlug") String contestSlug) {
        form.validate(bindingResult);

        if (bindingResult.hasErrors()) {
            Optional<ContestDao> contest = this.contestService.fetchBySlug(contestSlug);
            if (contest.isEmpty()) {
                throw NotFoundException.contestNotFoundBySlug(contestSlug);
            }
            model.addAttribute("Contest", contest.get());
            model.addAttribute("AllTags", this.contestTagService.listTagsStartingWith("ALL"));
            return "tags/contest-manage";
        }

        Optional<ContestDao> contest = this.contestService.fetchBySlug(contestSlug);
        if (contest.isEmpty()) {
            throw NotFoundException.contestNotFoundBySlug(contestSlug);
        }

        if (form.getTagToAdd() != null && form.getTagToAdd().strip().length() > 0) {
            Optional<ContestTagDao> tagToAdd = this.contestTagService.fetchByName(form.getTagToAdd().strip());
            if (tagToAdd.isPresent()) {
                this.contestService.addContestTag(contest.get(), tagToAdd.get());
            }
        }

        if (form.getTagToRemove() != null && form.getTagToRemove().strip().length() > 0) {
            Optional<ContestTagDao> tagToRemove = this.contestTagService.fetchBySlug(form.getTagToRemove().strip());
            if (tagToRemove.isPresent()) {
                this.contestService.removeContestTag(contest.get(), tagToRemove.get());
            }
        }

        return "redirect:/contests/" + contestSlug + "/tags";
    }

    @IsBbrSuperuser
    @GetMapping("/contests/{groupSlug:[\\-\\dA-Z]{2,}}/tags")
    public String manageGroupTags(Model model, @PathVariable("groupSlug") String groupSlug) {
        Optional<ContestGroupDao> group = this.contestGroupService.fetchBySlug(groupSlug);
        if (group.isEmpty()) {
            throw NotFoundException.groupNotFoundBySlug(groupSlug);
        }

        model.addAttribute("Group", group.get());
        model.addAttribute("Form", new ContestTagManageForm());
        model.addAttribute("AllTags", this.contestTagService.listTagsStartingWith("ALL"));
        return "tags/group-manage";
    }

    @IsBbrSuperuser
    @PostMapping("/contests/{groupSlug:[\\-\\dA-Z]{2,}}/tags")
    public String saveGroupTags(Model model, @Valid @ModelAttribute("Form") ContestTagManageForm form, BindingResult bindingResult, @PathVariable("groupSlug") String groupSlug) {
        form.validate(bindingResult);

        if (bindingResult.hasErrors()) {
            Optional<ContestGroupDao> group = this.contestGroupService.fetchBySlug(groupSlug);
            if (group.isEmpty()) {
                throw NotFoundException.groupNotFoundBySlug(groupSlug);
            }
            model.addAttribute("Group", group.get());
            model.addAttribute("AllTags", this.contestTagService.listTagsStartingWith("ALL"));
            return "tags/group-manage";
        }

        Optional<ContestGroupDao> group = this.contestGroupService.fetchBySlug(groupSlug);
        if (group.isEmpty()) {
            throw NotFoundException.groupNotFoundBySlug(groupSlug);
        }

        if (form.getTagToAdd() != null && form.getTagToAdd().strip().length() > 0) {
            Optional<ContestTagDao> tagToAdd = this.contestTagService.fetchByName(form.getTagToAdd().strip());
            if (tagToAdd.isPresent()) {
                this.contestGroupService.addGroupTag(group.get(), tagToAdd.get());
            }
        }

        if (form.getTagToRemove() != null && form.getTagToRemove().strip().length() > 0) {
            Optional<ContestTagDao> tagToRemove = this.contestTagService.fetchBySlug(form.getTagToRemove().strip());
            if (tagToRemove.isPresent()) {
                this.contestGroupService.removeGroupTag(group.get(), tagToRemove.get());
            }
        }

        return "redirect:/contests/" + groupSlug + "/tags";
    }

}
