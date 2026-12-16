package uk.co.bbr.services.email;

import uk.co.bbr.services.security.dao.SiteUserDao;

public interface EmailService {
    void sendActivationEmail(String email, String activationKey);

    void sendFeedbackEmail(SiteUserDao user, String feedbackComment, String feedbackOffset, String submitter);

    void sendFeedbackAssignmentEmail(SiteUserDao user, String feedbackComment, String feedbackUrl, String assigner, String status);

    void sendResetPasswordEmail(SiteUserDao siteUserDao);
}
