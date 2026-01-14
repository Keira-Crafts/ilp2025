package uk.ac.ed.acp.cw2.domain;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import uk.ac.ed.acp.cw2.domain.exceptions.StrictDoubleException;

public class StrictDoubleDeserializer extends JsonDeserializer<Double> {

  @Override
  public Double deserialize(JsonParser p, DeserializationContext txt)
      throws StrictDoubleException, IOException {
    if (!p.currentToken().isNumeric()) {
      throw new JsonParseException(p, "Invalid numeric value: expected a number");
    }
    return p.getDoubleValue();
  }
}
