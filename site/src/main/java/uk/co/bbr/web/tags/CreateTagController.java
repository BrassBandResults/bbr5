package uk.co.bbr.web.tags;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import uk.co.bbr.services.framework.ValidationException;
import uk.co.bbr.services.tags.ContestTagService;
import uk.co.bbr.web.tags.forms.TagCreateForm;
import uk.co.bbr.web.security.annotations.IsBbrMember;

import jakarta.validation.Valid;

@Controller
@RequiredArgsConstructor
public class CreateTagController {

    private final ContestTagService contestTagService;


    @IsBbrMember
    @GetMapping("/create/tag")
    public String createGet(Model model) {

        model.addAttribute("TagForm", new TagCreateForm());

        return "tags/create";
    }

    @IsBbrMember
    @PostMapping("/create/tag")
    public String createPost(@Valid @ModelAttribute("TagForm") TagCreateForm submittedTag, BindingResult bindingResult) {

        submittedTag.validate(bindingResult);

        if (bindingResult.hasErrors()) {
            return "tags/create";
        }

        try {
            this.contestTagService.create(submittedTag.getName());
            return "redirect:/tags";
        } catch (ValidationException validationException) {
            bindingResult.addError(new ObjectError("name", validationException.getMessage()));
            return "tags/create";
        }
    }
}
