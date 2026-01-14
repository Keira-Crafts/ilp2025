package uk.ac.ed.acp.cw2.web.inbound;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import uk.ac.ed.acp.cw2.domain.exceptions.PolygonIsInvalidException;
import uk.ac.ed.acp.cw2.domain.exceptions.StrictDoubleException;

// teh advice class defining how to handle exceptions
@RestControllerAdvice
public class DroneControllerAdvice {

  @ExceptionHandler(PolygonIsInvalidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  String regionIsNotEnclosedHandler(PolygonIsInvalidException ex) {
    return ex.getMessage();
  }

  @ExceptionHandler(StrictDoubleException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  String strictDoubleHandler(StrictDoubleException ex) {
    return ex.getMessage();
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public Map<String, String> handlePositionValidationException(MethodArgumentNotValidException ex) {
    var errors = new HashMap<String, String>();
    ex.getBindingResult()
        .getAllErrors()
        .forEach(
            (error) -> {
              String fieldName = ((FieldError) error).getField();
              String errorMessage = error.getDefaultMessage();
              errors.put(fieldName, errorMessage);
            });
    return errors;
  }
}
