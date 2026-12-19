package uk.co.bbr.web.tags.forms;

import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;

@Getter
@Setter
public class ContestTagManageForm {
    private String tagToAdd;
    private String tagToRemove;

    public void validate(BindingResult bindingResult) {
        boolean hasAdd = this.tagToAdd != null && this.tagToAdd.strip().length() > 0;
        boolean hasRemove = this.tagToRemove != null && this.tagToRemove.strip().length() > 0;

        if (!hasAdd && !hasRemove) {
            bindingResult.addError(new ObjectError("tag", "page.tag-manage.errors.no-action"));
        }
    }
}
