package tuan.dao.project.shared.exception;

public class CampaignNameConflictException extends DomainException {
    public CampaignNameConflictException(String message) {
        super(message);
    }
}
