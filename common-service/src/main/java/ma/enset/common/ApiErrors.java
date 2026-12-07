package ma.enset.common;

import java.util.concurrent.TimeoutException;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.NoHandlerForCommandException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.axonframework.queryhandling.NoHandlerForQueryException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(CommandExecutionException.class)
    ProblemDetail command(CommandExecutionException failure) {
        return failure.<BusinessRejection>getDetails()
                .map(detail -> problem(detail.status(), detail.message()))
                .orElseGet(() -> {
                    Throwable cause = failure.getCause();
                    if (cause instanceof AggregateNotFoundException ||
                            (cause != null && cause.getMessage() != null &&
                                    cause.getMessage().contains(AggregateNotFoundException.class.getName()))) {
                        return problem(404, "Agrégat introuvable.");
                    }
                    return problem(503, "La commande n’a pas pu être confirmée.");
                });
    }

    @ExceptionHandler(AggregateNotFoundException.class)
    ProblemDetail missing() {
        return problem(404, "Agrégat introuvable.");
    }

    @ExceptionHandler({NoHandlerForCommandException.class, NoHandlerForQueryException.class, TimeoutException.class})
    ProblemDetail unavailable() {
        return problem(503, "Service métier indisponible. Réessayez.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail malformed() {
        return problem(400, "Corps JSON invalide. Vérifiez les types et les valeurs autorisées.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException failure) {
        var field = failure.getBindingResult().getFieldError();
        return problem(400, field == null ? "Requête invalide." : field.getField() + " : " + field.getDefaultMessage());
    }

    private ProblemDetail problem(int status, String detail) {
        var problem = ProblemDetail.forStatus(status);
        problem.setDetail(detail);
        return problem;
    }
}
