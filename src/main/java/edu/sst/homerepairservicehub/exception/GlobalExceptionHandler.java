package edu.sst.homerepairservicehub.exception;

import edu.sst.homerepairservicehub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;


@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(CustomerProfileNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleCustomerProfileNotFound(
		CustomerProfileNotFoundException ex,
		HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(RepairRequestNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleRepairRequestNotFound(
		RepairRequestNotFoundException ex,
		HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(DuplicateCustomerProfileEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateCustomerProfileEmail(
		DuplicateCustomerProfileEmailException ex,
		HttpServletRequest request
	) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
		InvalidRequestException ex,
		HttpServletRequest request
	) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(
		MethodArgumentNotValidException ex,
		HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			String message = fieldError.getDefaultMessage() != null
				? fieldError.getDefaultMessage()
				: "Invalid value";
			errors.putIfAbsent(fieldError.getField(), message);
		}
		for (ObjectError globalError : ex.getBindingResult().getGlobalErrors()) {
			String message = globalError.getDefaultMessage() != null
				? globalError.getDefaultMessage()
				: "Invalid request";
			errors.putIfAbsent(globalError.getObjectName(), message);
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
	public ResponseEntity<ErrorResponse> handleParameterValidation(
		Exception ex,
		HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (ex instanceof ConstraintViolationException cve) {
			for (ConstraintViolation<?> violation : cve.getConstraintViolations()) {
				String path = violation.getPropertyPath().toString();
				int lastDot = path.lastIndexOf('.');
				String paramName = (lastDot >= 0 && lastDot < path.length() - 1)
					? path.substring(lastDot + 1)
					: path;
				String message = violation.getMessage() != null ? violation.getMessage() : "Invalid value";
				errors.putIfAbsent(paramName, message);
			}
		} else if (ex instanceof HandlerMethodValidationException hmve) {
			for (ParameterValidationResult result : hmve.getParameterValidationResults()) {
				String paramName = result.getMethodParameter().getParameterName();
				if (paramName == null || paramName.isBlank()) {
					paramName = "parameter";
				}
				for (MessageSourceResolvable resolvable : result.getResolvableErrors()) {
					String message = resolvable.getDefaultMessage() != null
						? resolvable.getDefaultMessage()
						: "Invalid value";
					errors.putIfAbsent(paramName, message);
				}
			}
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({
		HttpMessageNotReadableException.class,
		MethodArgumentTypeMismatchException.class,
		MissingServletRequestParameterException.class
	})
	public ResponseEntity<ErrorResponse> handleMalformedRequest(
		Exception ex,
		HttpServletRequest request
	) {
		if (ex instanceof MissingServletRequestParameterException missingParam) {
			String name = missingParam.getParameterName();
			String message = "Missing required parameter '" + name + "'";
			return buildResponse(HttpStatus.BAD_REQUEST, message, request, Map.of(name, message));
		}
		if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
			String name = mismatch.getName();
			String message = "Invalid value for parameter '" + name + "'";
			return buildResponse(HttpStatus.BAD_REQUEST, message, request, Map.of(name, message));
		}
		return buildResponse(
			HttpStatus.BAD_REQUEST,
			"Malformed JSON request body",
			request,
			Map.of()
		);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotSupported(
		HttpRequestMethodNotSupportedException ex,
		HttpServletRequest request
	) {
		return buildResponse(
			HttpStatus.METHOD_NOT_ALLOWED,
			ex.getMessage() != null ? ex.getMessage() : "Method not allowed",
			request,
			Map.of()
		);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
		HttpMediaTypeNotSupportedException ex,
		HttpServletRequest request
	) {
		return buildResponse(
			HttpStatus.UNSUPPORTED_MEDIA_TYPE,
			ex.getMessage() != null ? ex.getMessage() : "Unsupported media type",
			request,
			Map.of()
		);
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ResponseEntity<ErrorResponse> handleMediaTypeNotAcceptable(
		HttpMediaTypeNotAcceptableException ex,
		HttpServletRequest request
	) {
		return buildResponse(
			HttpStatus.NOT_ACCEPTABLE,
			ex.getMessage() != null ? ex.getMessage() : "Not acceptable",
			request,
			Map.of()
		);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoResourceFound(
		NoResourceFoundException ex,
		HttpServletRequest request
	) {
		return buildResponse(
			HttpStatus.NOT_FOUND,
			"Resource not found",
			request,
			Map.of()
		);
	}

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<ErrorResponse> handleResponseStatus(
		ResponseStatusException ex,
		HttpServletRequest request
	) {
		int statusCode = ex.getStatusCode().value();
		String message = ex.getReason() != null ? ex.getReason() : ex.getMessage();
		ErrorResponse body = new ErrorResponse(statusCode, message, request.getRequestURI(), Map.of());
		return ResponseEntity.status(statusCode).body(body);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> catchAll(
		Exception ex,
		HttpServletRequest request
	) {
		logger.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
		return buildResponse(
			HttpStatus.INTERNAL_SERVER_ERROR,
			"Internal server error",
			request,
			Map.of()
		);
	}

	private ResponseEntity<ErrorResponse> buildResponse(
		HttpStatus status,
		String message,
		HttpServletRequest request,
		Map<String, String> errors
	) {
		ErrorResponse body = new ErrorResponse(
			status.value(),
			message,
			request.getRequestURI(),
			errors
		);
		return ResponseEntity.status(status).body(body);
	}
}
