package uk.co.bbr.web.tags.forms;

import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import uk.co.bbr.services.tags.dao.ContestTagDao;

@Getter
@Setter
public class TagEditForm {
    private String name;

    public TagEditForm() {
    }

    public TagEditForm(ContestTagDao tag) {
        this.name = tag.getName();
    }

    public void validate(BindingResult bindingResult) {
        if (this.name == null || this.name.strip().length() == 0) {
            bindingResult.addError(new ObjectError("name", "page.tag-edit.errors.name-required"));
        }
    }
}
