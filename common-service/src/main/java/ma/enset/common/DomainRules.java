package ma.enset.common;

import org.axonframework.commandhandling.CommandExecutionException;

public final class DomainRules {
    private DomainRules() {}

    public static void require(boolean condition, int status, String message) {
        if (!condition) {
            throw new CommandExecutionException(message, null, new BusinessRejection(status, message));
        }
    }

    public static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    public static boolean isRib(String value) {
        return value != null && value.matches("[0-9]{24}");
    }
}
