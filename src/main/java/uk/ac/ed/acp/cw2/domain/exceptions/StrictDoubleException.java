package uk.ac.ed.acp.cw2.domain.exceptions;

// exception thrown when the lat and lng values for a position are provided as a string rather than
// a double/integer
public class StrictDoubleException extends RuntimeException {
  public StrictDoubleException() {
    super("Expected numeric value, got a string value");
  }
}
