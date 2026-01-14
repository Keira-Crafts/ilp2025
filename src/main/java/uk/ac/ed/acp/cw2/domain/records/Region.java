package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Region(
    @NotBlank(message = "Region must have a name") String name,
    @NotNull(message = "Vertices list must not be null")
        @NotEmpty(message = "Vertices list must not be empty")
        @Valid
        List<Position> vertices) {
  public Region {
    // Defensive copy in the constructor
    if (vertices == null) {
      throw new IllegalArgumentException("Vertices list must not be null");
    }
    vertices = List.copyOf(vertices);
  }

  public List<Position> vertices() {
    // Return unmodifiable copy
    return List.copyOf(vertices);
  }
}
