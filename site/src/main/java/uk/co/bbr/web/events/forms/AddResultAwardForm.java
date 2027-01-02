package uk.co.bbr.web.events.forms;

import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;

@Getter
@Setter
public class AddResultAwardForm {
    private String awardTypeId;
    private String description;

    public AddResultAwardForm() {
        super();
    }

    public void validate(BindingResult bindingResult) {
        if (this.awardTypeId == null || this.awardTypeId.trim().isEmpty()) {
            bindingResult.addError(new ObjectError("awardTypeId", "page.edit-result-awards.errors.award-type-required"));
        }
    }
}
