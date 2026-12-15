package dispatch;

public interface DispatchCommand {
    void execute();
    void undo();
    String getAuditEntry();
}