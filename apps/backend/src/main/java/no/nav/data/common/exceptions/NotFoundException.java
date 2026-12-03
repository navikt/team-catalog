package no.nav.data.common.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class NotFoundException extends RuntimeException {
	public NotFoundException(String message) {
		super(message);
	}

	public static NotFoundException resourceNotFound(String navIdent) {
		return new NotFoundException(String.format("Resource not found for navIdent=%s", navIdent));
	}
}
