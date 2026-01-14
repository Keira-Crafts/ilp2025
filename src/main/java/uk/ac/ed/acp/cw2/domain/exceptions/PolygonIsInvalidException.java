package uk.ac.ed.acp.cw2.domain.exceptions;

// exception thrown when polygon provided is invalid
public class PolygonIsInvalidException extends RuntimeException {
  public PolygonIsInvalidException() {
    super("Polygon is invalid");
  }
}
