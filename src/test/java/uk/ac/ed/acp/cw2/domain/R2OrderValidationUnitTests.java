package uk.ac.ed.acp.cw2.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.ac.ed.acp.cw2.domain.records.MedDispatchRec;
import uk.ac.ed.acp.cw2.domain.records.Position;
import uk.ac.ed.acp.cw2.domain.records.requirements;

class R2OrderValidationUnitTests {

  private static Validator validator;

  private static final String CAPACITY_MESSAGE = "Capacity must be defined";
  private static final String ID_MESSAGE = "ID must be defined";
  private static final String REQUIREMENTS_MESSAGE = "Requirements must be defined";
  private static final String DELIVERY_MESSAGE = "Delivery must be defined";

  @BeforeAll
  static void setupValidator() {
    ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    validator = factory.getValidator();
  }

  // ----------------------------
  // requirements record
  // ----------------------------

  @Test
  void requirements_whenCoolingAndHeatingNull_defaultsToFalse() {
    var req = new requirements(10.0, null, null, null);
    assertThat(req.cooling()).isFalse();
    assertThat(req.heating()).isFalse();
  }

  @Test
  void requirements_whenMaxCostNull_defaultsToLargeValue() {
    var req = new requirements(10.0, false, false, null);
    assertThat(req.maxCost()).isEqualTo(10000000.0);
  }

  @Test
  void requirements_whenMaxCostZero_defaultsToLargeValue() {
    var req = new requirements(10.0, false, false, 0.0);
    assertThat(req.maxCost()).isEqualTo(10000000.0);
  }

  @Test
  void requirements_whenCoolingTrueHeatingNull_setsCoolingTrueHeatingFalse() {
    var req = new requirements(5.0, true, null, null);
    assertThat(req.cooling()).isTrue();
    assertThat(req.heating()).isFalse();
  }

  @Test
  void requirements_whenCoolingNullHeatingTrue_setsCoolingFalseHeatingTrue() {
    var req = new requirements(5.0, null, true, null);
    assertThat(req.cooling()).isFalse();
    assertThat(req.heating()).isTrue();
  }

  @Test
  void requirements_whenCoolingAndHeatingBothTrue_throwsIllegalArgumentException() {
    assertThatThrownBy(() -> new requirements(5.0, true, true, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Cooling and heating cannot both be true.");
  }

  @Test
  void requirements_whenCapacityNull_validationFails() {
    var req = new requirements(null, false, false, null);
    assertViolations(req, 1, CAPACITY_MESSAGE);
  }

  // ----------------------------
  // MedDispatchRec record
  // ----------------------------

  @Test
  void medDispatchRec_whenAllRequiredFieldsPresent_validationSucceeds() {
    var req = new requirements(1.0, null, null, null);
    var delivery = new Position(55.942617, -3.192473);
    var rec =
        new MedDispatchRec(123, LocalDate.of(2025, 11, 13), LocalTime.of(10, 0), req, delivery);

    assertViolations(rec, 0);
  }

  @ParameterizedTest
  @MethodSource("missingRequiredDispatchFieldCases")
  void medDispatchRec_whenRequiredFieldMissing_validationFails(
      MedDispatchRec record, String expectedMessage) {
    assertViolations(record, 1, expectedMessage);
  }

  static Stream<Arguments> missingRequiredDispatchFieldCases() {
    var req = new requirements(1.0, null, null, null);
    var delivery = new Position(0.0, 0.0);

    return Stream.of(
        Arguments.of(new MedDispatchRec(null, null, null, req, delivery), ID_MESSAGE),
        Arguments.of(new MedDispatchRec(1, null, null, null, delivery), REQUIREMENTS_MESSAGE),
        Arguments.of(new MedDispatchRec(1, null, null, req, null), DELIVERY_MESSAGE));
  }

  // ----------------------------
  // requestedAt helper methods
  // ----------------------------

  @ParameterizedTest
  @MethodSource("requestedAtCases")
  void requestedAt_helpers_behaveAsExpected(
      LocalDate date, LocalTime time, LocalDate expectedDate, LocalTime expectedTime) {

    var rec =
        new MedDispatchRec(
            1, date, time, new requirements(1.0, null, null, null), new Position(0.0, 0.0));

    assertThat(rec.requestedAtDate()).isEqualTo(expectedDate);
    assertThat(rec.requestedAtTime()).isEqualTo(expectedTime);
  }

  static Stream<Arguments> requestedAtCases() {
    return Stream.of(
        Arguments.of(null, null, null, null),
        Arguments.of(LocalDate.of(2025, 11, 13), null, LocalDate.of(2025, 11, 13), null),
        Arguments.of(null, LocalTime.of(12, 30), null, LocalTime.of(12, 30)),
        Arguments.of(
            LocalDate.of(2025, 11, 13),
            LocalTime.of(10, 0),
            LocalDate.of(2025, 11, 13),
            LocalTime.of(10, 0)));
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
