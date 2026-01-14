package uk.ac.ed.acp.cw2.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import uk.ac.ed.acp.cw2.domain.records.Position;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Capability;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.Availability;

class R1RecordValidationUnitTests {

  private static Validator validator;
  private static final String LATITUDE_MESSAGE = "The latitude of the position must be defined";
  private static final String LONGITUDE_MESSAGE = "The longitude of the position must be defined";

  @BeforeAll
  static void setupValidator() {
    ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    validator = factory.getValidator();
  }

  // ----------------------------
  // Position record
  // ----------------------------

  @Test
  void position_whenValid_validationSucceeds() {
    var position = new Position(55.942617, -3.192473);
    assertViolations(position, 0);
  }

  @Test
  void position_whenLatNull_validationFails() {
    var position = new Position(null, -3.192473);
    assertViolations(position, 1, LATITUDE_MESSAGE);
  }

  @Test
  void position_whenLngNull_validationFails() {
    var position = new Position(55.942617, null);
    assertViolations(position, 1, LONGITUDE_MESSAGE);
  }

  @Test
  void position_whenBothNull_validationFails() {
    var position = new Position(null, null);
    assertViolations(position, 2, LATITUDE_MESSAGE, LONGITUDE_MESSAGE);
  }

  @ParameterizedTest(name = "lat={0}, lng={1} -> {2}")
  @CsvSource({
    "-90.0001, 0.0, Latitude must be between -90 and 90",
    "90.0001, 0.0, Latitude must be between -90 and 90",
    "0.0, -180.0001, Longitude must be between -180 and 180",
    "0.0, 180.0001, Longitude must be between -180 and 180"
  })
  void position_outOfRange_throwsIllegalArgumentException(double lat, double lng, String message) {
    assertThatThrownBy(() -> new Position(lat, lng))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(message);
  }

  @Test
  void position_whenOnBoundaries_validationSucceeds() {
    assertViolations(new Position(-90.0, 0.0), 0);
    assertViolations(new Position(90.0, 0.0), 0);
    assertViolations(new Position(0.0, -180.0), 0);
    assertViolations(new Position(0.0, 180.0), 0);
  }

  // ----------------------------
  // Availability
  // ----------------------------

  @Test
  void availability_whenValidFromBeforeUntil_isAccepted() {
    // DayOfWeek.valueOf expects uppercase enum names, e.g. "MONDAY"
    assertThat(new Availability("MONDAY", "09:00", "17:00")).isNotNull();
  }

  @Test
  void availability_whenFromEqualsUntil_isAccepted() {
    assertThat(new Availability("MONDAY", "09:00", "09:00")).isNotNull();
  }

  @Test
  void availability_whenDayOfWeekMissing_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability(null, "09:00", "17:00"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("dayOfWeek must be provided");
  }

  @Test
  void availability_whenDayOfWeekBlank_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("   ", "09:00", "17:00"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("dayOfWeek must be provided");
  }

  @Test
  void availability_whenFromMissing_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("MONDAY", null, "17:00"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("from must be provided");
  }

  @Test
  void availability_whenUntilMissing_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("MONDAY", "09:00", null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("until must be provided");
  }

  @Test
  void availability_whenDayOfWeekInvalid_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("MON", "09:00", "17:00"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("dayOfWeek must be a valid DayOfWeek (e.g., MONDAY)");
  }

  @Test
  void availability_whenFromTimeInvalidFormat_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("MONDAY", "9am", "17:00"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("from must be in HH:mm format");
  }

  @Test
  void availability_whenUntilTimeInvalidFormat_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("MONDAY", "09:00", "5pm"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("until must be in HH:mm format");
  }

  @Test
  void availability_whenFromAfterUntil_throwsWithMessage() {
    assertThatThrownBy(() -> new Availability("MONDAY", "18:00", "17:00"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("from must be before or equal to until");
  }

  // ----------------------------
  // Capability
  // ----------------------------

  @Test
  void capability_whenAllFieldsPresent_isAccepted() {
    var cap =
        new Capability(
            false, // cooling
            false, // heating
            10.0, // capacity
            100, // maxMoves
            1.0, // costPerMove
            5.0, // costInitial
            2.0 // costFinal
            );
    assertThat(cap).isNotNull();
  }

  @ParameterizedTest(name = "capability missing {0} -> throws")
  @ValueSource(
      strings = {
        "cooling",
        "heating",
        "capacity",
        "maxMoves",
        "costPerMove",
        "costInitial",
        "costFinal"
      })
  void capability_missingRequiredField_throwsIllegalArgumentException(String missingField) {
    assertThatThrownBy(
            () -> {
              switch (missingField) {
                case "cooling" -> new Capability(null, false, 10.0, 100, 1.0, 5.0, 2.0);
                case "heating" -> new Capability(false, null, 10.0, 100, 1.0, 5.0, 2.0);
                case "capacity" -> new Capability(false, false, null, 100, 1.0, 5.0, 2.0);
                case "maxMoves" -> new Capability(false, false, 10.0, null, 1.0, 5.0, 2.0);
                case "costPerMove" -> new Capability(false, false, 10.0, 100, null, 5.0, 2.0);
                case "costInitial" -> new Capability(false, false, 10.0, 100, 1.0, null, 2.0);
                case "costFinal" -> new Capability(false, false, 10.0, 100, 1.0, 5.0, null);
                default -> throw new IllegalStateException("Unexpected field: " + missingField);
              }
            })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(missingField + " must be provided");
  }

  static Stream<Arguments> availabilityMissingFieldCases() {
    return Stream.of(
        Arguments.of(null, "09:00", "17:00", "dayOfWeek must be provided"),
        Arguments.of("   ", "09:00", "17:00", "dayOfWeek must be provided"),
        Arguments.of("MONDAY", null, "17:00", "from must be provided"),
        Arguments.of("MONDAY", "09:00", null, "until must be provided"));
  }

  @ParameterizedTest(name = "day={0}, from={1}, until={2} -> {3}")
  @MethodSource("availabilityMissingFieldCases")
  void availability_missingField_throws(String day, String from, String until, String message) {
    assertThatThrownBy(() -> new Availability(day, from, until))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(message);
  }

  // ----------------------------
  // helper
  // ----------------------------

  private <T> void assertViolations(T object, int expectedSize, String... expectedMessages) {
    Set<ConstraintViolation<T>> violations = validator.validate(object);
    assertThat(violations).hasSize(expectedSize);

    if (expectedMessages.length > 0) {
      assertThat(violations)
          .extracting(ConstraintViolation::getMessage)
          .containsExactlyInAnyOrder(expectedMessages);
    }
  }
}
