package com.jimmyerc.ftask.shared.presentation;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.exception.DomainException;
import com.jimmyerc.ftask.shared.domain.exception.ForbiddenException;
import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;
import com.jimmyerc.ftask.shared.domain.exception.ServiceUnavailableException;
import com.jimmyerc.ftask.shared.domain.exception.TooManyRequestsException;
import com.jimmyerc.ftask.shared.domain.exception.UnauthorizedException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every error into an RFC 9457 {@code application/problem+json} response.
 * Spring MVC's own exceptions (malformed JSON, wrong method, upload too large...)
 * are handled by {@link ResponseEntityExceptionHandler}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(DomainException.class)
	ResponseEntity<ProblemDetail> handleDomain(DomainException ex) {
		return problem(statusOf(ex), ex.getMessage());
	}

	@ExceptionHandler(InvalidBearerTokenException.class)
	ResponseEntity<ProblemDetail> handleInvalidToken(InvalidBearerTokenException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "Invalid or expired access token");
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "Authentication required");
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
		return problem(HttpStatus.FORBIDDEN, "Access denied");
	}

	/** Safety net for races the use cases cannot see, e.g. two registrations with the same email. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex) {
		log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
		return problem(HttpStatus.CONFLICT, "The request conflicts with existing data");
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
		log.error("Unexpected error", ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail body = ex.getBody();
		body.setDetail("One or more fields are invalid");
		List<InvalidField> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(GlobalExceptionHandler::toInvalidField)
				.toList();
		body.setProperty("errors", errors);
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	private static InvalidField toInvalidField(FieldError error) {
		return new InvalidField(error.getField(), error.getDefaultMessage());
	}

	private static HttpStatus statusOf(DomainException ex) {
		return switch (ex) {
			case InvalidRequestException e -> HttpStatus.BAD_REQUEST;
			case UnauthorizedException e -> HttpStatus.UNAUTHORIZED;
			case ForbiddenException e -> HttpStatus.FORBIDDEN;
			case ResourceNotFoundException e -> HttpStatus.NOT_FOUND;
			case ConflictException e -> HttpStatus.CONFLICT;
			case TooManyRequestsException e -> HttpStatus.TOO_MANY_REQUESTS;
			case ServiceUnavailableException e -> HttpStatus.SERVICE_UNAVAILABLE;
			default -> HttpStatus.BAD_REQUEST;
		};
	}

	private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
		return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
	}

	public record InvalidField(String field, String message) {
	}

}
