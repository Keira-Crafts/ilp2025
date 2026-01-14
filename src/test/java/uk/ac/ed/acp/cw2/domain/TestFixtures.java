package uk.ac.ed.acp.cw2.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import uk.ac.ed.acp.cw2.domain.records.MedDispatchRec;
import uk.ac.ed.acp.cw2.domain.records.Position;
import uk.ac.ed.acp.cw2.domain.records.requirements;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Capability;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Drone;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.Availability;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.Drones;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.DronesForServicePoints;
import uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint.RestrictedArea;
import uk.ac.ed.acp.cw2.web.outbound.records.ServicePointsEndpoint.ServicePoints;

public final class TestFixtures {
  private TestFixtures() {}

  /*
  Test Fixtures for dispatches
   */
  public static final MedDispatchRec SINGLE_VALID_DISPATCH =
      new MedDispatchRec(
          1001,
          null,
          null,
          new requirements(1.0, false, false, 5000.0),
          new Position(55.94488, -3.18620));
  public static final List<MedDispatchRec> VALID_DISPATCHES =
      List.of(
          new MedDispatchRec(
              1,
              LocalDate.of(2026, 1, 5), // Monday
              LocalTime.of(12, 0),
              new requirements(1.0, false, false, 5000.0),
              new Position(55.94488, -3.18620)),
          new MedDispatchRec(
              2,
              LocalDate.of(2026, 1, 5),
              LocalTime.of(12, 0),
              new requirements(2.0, false, false, 5000.0),
              new Position(55.94495, -3.18615)),
          new MedDispatchRec(
              3,
              LocalDate.of(2026, 1, 5),
              LocalTime.of(12, 0),
              new requirements(1.0, true, false, 8000.0), // cooling only
              new Position(55.94472, -3.18605)),
          new MedDispatchRec(
              4,
              LocalDate.of(2026, 1, 5),
              LocalTime.of(12, 0),
              new requirements(1.5, false, true, 8000.0), // heating only
              new Position(55.94460, -3.18640)),
          new MedDispatchRec(
              5,
              LocalDate.of(2026, 1, 5),
              LocalTime.of(12, 0),
              new requirements(3.0, false, false, 12000.0),
              new Position(55.98130, -3.17740)),
          new MedDispatchRec(
              6,
              LocalDate.of(2026, 1, 5),
              LocalTime.of(12, 0),
              new requirements(2.0, true, false, 12000.0),
              new Position(55.98110, -3.17720)));
  /*
    Test fixtures for the ServicePoints endpoint data.
    Based on the provided JSON (alt ignored).
  */
  public static final List<ServicePoints> MOCK_SERVICE_POINTS_LOCATIONS =
      List.of(
          new ServicePoints(
              "Appleton Tower",
              1,
              new Position(
                  55.94468066708487, // lat
                  -3.1863580788986368 // lng
                  )),
          new ServicePoints(
              "Ocean Terminal", 2, new Position(55.981186279333656, -3.17732611501824)));

  /*
    Test fixtures for the RestrictedAreas endpoint data. (limits + alt ignored).
    I used the real data provided to us by our client.
  */
  public static final List<RestrictedArea> MOCK_RESTRICTED_AREAS =
      List.of(
          new RestrictedArea(
              "George Square Area",
              1,
              List.of(
                  new Position(55.94402412577528, -3.190578818321228),
                  new Position(55.94284650540911, -3.1899887323379517),
                  new Position(55.94328811724263, -3.187097311019897),
                  new Position(55.944477740393744, -3.187682032585144),
                  new Position(55.94402412577528, -3.190578818321228))),
          new RestrictedArea(
              "Dr Elsie Inglis Quadrangle",
              2,
              List.of(
                  new Position(55.94519570234043, -3.1907182931900024),
                  new Position(55.94498241796357, -3.1906163692474365),
                  new Position(55.94507554227258, -3.1900262832641597),
                  new Position(55.94529783810495, -3.190133571624756),
                  new Position(55.94519570234043, -3.1907182931900024) // closed
                  )),
          new RestrictedArea(
              "Bristo Square Open Area",
              3,
              List.of(
                  new Position(55.94552313663306, -3.189543485641479),
                  new Position(55.94553214854692, -3.189382553100586),
                  new Position(55.94544803726933, -3.189259171485901),
                  new Position(55.94533688994374, -3.1892001628875732),
                  new Position(55.94519570234043, -3.189194798469543),
                  new Position(55.94511759833873, -3.189135789871216),
                  new Position(55.9452738061846, -3.188138008117676),
                  new Position(55.946105902745614, -3.1885510683059692),
                  new Position(55.94555918427592, -3.1895381212234497),
                  new Position(55.94552313663306, -3.189543485641479) // closed
                  )),
          new RestrictedArea(
              "Bayes Central Area",
              4,
              List.of(
                  new Position(55.94520696732767, -3.1876927614212036),
                  new Position(55.9449621408666, -3.187555968761444),
                  new Position(55.94505676722831, -3.186981976032257),
                  new Position(55.94536993377657, -3.1872327625751495),
                  new Position(55.9453361389472, -3.1874459981918335),
                  new Position(55.94519344934259, -3.1873735785484314),
                  new Position(55.94515665035927, -3.1875935196876526),
                  new Position(55.94521973430925, -3.187624365091324),
                  new Position(55.94520696732767, -3.1876927614212036) // closed
                  )));

  /*
    Test fixtures for the Drones endpoint data.
    Real drones: just a list of drones with random data, some are invalid (e.g., both cooling and heating being true at the same time) while some others are valid.
  */
  public static final List<Drone> REAL_DRONES_EXTREME_CASES =
      List.of(
          // Drone 100 — available every day
          new Drone("100", "Drone 100", new Capability(true, false, 10.0, 1500, 0.03, 3.0, 3.0)),

          // Drone 101 — never available
          new Drone("101", "Drone 101", new Capability(false, false, 5.0, 500, 0.02, 1.0, 1.0)));
    public static final List<Drone> REAL_DRONES =
            List.of(
                    new Drone("1", "Drone 1", new Capability(true, false, 4.0, 2000, 0.01, 4.3, 6.5)),
                    new Drone("2", "Drone 2", new Capability(false, true, 8.0, 1000, 0.03, 2.6, 5.4)),
                    new Drone("3", "Drone 3", new Capability(false, false, 20.0, 4000, 0.05, 9.5, 11.5)),
                    new Drone("4", "Drone 4", new Capability(false, true, 8.0, 1000, 0.02, 1.4, 2.5)),
                    new Drone("5", "Drone 5", new Capability(true, false, 12.0, 1500, 0.04, 1.8, 3.5)),
                    new Drone("6", "Drone 6", new Capability(false, true, 4.0, 2000, 0.03, 3.0, 4.0)),
                    new Drone("7", "Drone 7", new Capability(false, true, 8.0, 1000, 0.015, 1.4, 2.2)),
                    new Drone("8", "Drone 8", new Capability(true, false, 20.0, 4000, 0.04, 5.4, 12.5)),
                    new Drone("9", "Drone 9", new Capability(true, false, 8.0, 1000, 0.06, 2.4, 1.5)),
                    new Drone("10", "Drone 10", new Capability(false, false, 12.0, 1500, 0.07, 1.4, 3.5)));

  /*
    Test fixtures for the DroneForServicePoint endpoint data.
    MOCK_SERVICE_POINTS: 2 service points.
    MOCK_SERVICE_POINTS_EXTREME_CASES_TWO_SERVICE_POINTS : 2 service points.
    MOCK_SERVICE_POINTS_EXTREME_CASES_ONE_SERVICE_POINT: 1 service point, no compatability for thursday.
  */
  // no compatible drones for TUESDAY
  public static final List<DronesForServicePoints>
      MOCK_SERVICE_POINTS_EXTREME_CASES_ONE_SERVICE_POINT =
          List.of(
              new DronesForServicePoints(
                  1,
                  List.of(
                      new Drones(
                          "100",
                          List.of(
                              new Availability("MONDAY", "00:00:00", "23:59:59"),
                              new Availability("WEDNESDAY", "00:00:00", "23:59:59"),
                              new Availability("THURSDAY", "00:00:00", "23:59:59"),
                              new Availability("FRIDAY", "00:00:00", "23:59:59"),
                              new Availability("SATURDAY", "00:00:00", "23:59:59"),
                              new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                      new Drones(
                          "101", List.of(new Availability("MONDAY", "00:00:00", "23:59:59"))))));
  public static final List<DronesForServicePoints>
      MOCK_SERVICE_POINTS_EXTREME_CASES_TWO_SERVICE_POINTS =
          List.of(
              // --- Service Point 1: Drone 100 (available almost every day)
              new DronesForServicePoints(
                  1,
                  List.of(
                      new Drones(
                          "100",
                          List.of(
                              new Availability("MONDAY", "00:00:00", "23:59:59"),
                              new Availability("WEDNESDAY", "00:00:00", "23:59:59"),
                              new Availability("THURSDAY", "00:00:00", "23:59:59"),
                              new Availability("FRIDAY", "00:00:00", "23:59:59"),
                              new Availability("SATURDAY", "00:00:00", "23:59:59"),
                              new Availability("SUNDAY", "00:00:00", "23:59:59"))))),

              // --- Service Point 2: Drone 101 (only available Monday)
              new DronesForServicePoints(
                  2,
                  List.of(
                      new Drones(
                          "101", List.of(new Availability("MONDAY", "00:00:00", "23:59:59"))))));
  public static final List<DronesForServicePoints> MOCK_SERVICE_POINTS =
      List.of(
          new DronesForServicePoints(
              1,
              List.of(
                  new Drones(
                      "1",
                      List.of(
                          new Availability("MONDAY", "00:00:00", "23:59:59"),
                          new Availability("WEDNESDAY", "00:00:00", "23:59:59"),
                          new Availability("THURSDAY", "12:00:00", "23:59:59"),
                          new Availability("FRIDAY", "12:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "2",
                      List.of(
                          new Availability("MONDAY", "12:00:00", "23:59:59"),
                          new Availability("TUESDAY", "00:00:00", "23:59:59"),
                          new Availability("WEDNESDAY", "00:00:00", "11:59:59"),
                          new Availability("THURSDAY", "00:00:00", "11:59:59"),
                          new Availability("FRIDAY", "00:00:00", "23:59:59"),
                          new Availability("SATURDAY", "12:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "3",
                      List.of(
                          new Availability("MONDAY", "00:00:00", "11:59:59"),
                          new Availability("TUESDAY", "12:00:00", "23:59:59"),
                          new Availability("THURSDAY", "12:00:00", "23:59:59"),
                          new Availability("FRIDAY", "12:00:00", "23:59:59"),
                          new Availability("SUNDAY", "12:00:00", "23:59:59"))),
                  new Drones(
                      "4",
                      List.of(
                          new Availability("MONDAY", "00:00:00", "11:59:59"),
                          new Availability("TUESDAY", "00:00:00", "11:59:59"),
                          new Availability("WEDNESDAY", "00:00:00", "23:59:59"),
                          new Availability("SATURDAY", "00:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "5",
                      List.of(
                          new Availability("TUESDAY", "00:00:00", "23:59:59"),
                          new Availability("THURSDAY", "00:00:00", "11:59:59"),
                          new Availability("FRIDAY", "00:00:00", "23:59:59"),
                          new Availability("SATURDAY", "00:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "11:59:59"))))),
          new DronesForServicePoints(
              2,
              List.of(
                  new Drones(
                      "6",
                      List.of(
                          new Availability("MONDAY", "00:00:00", "23:59:59"),
                          new Availability("WEDNESDAY", "00:00:00", "23:59:59"),
                          new Availability("THURSDAY", "12:00:00", "23:59:59"),
                          new Availability("FRIDAY", "12:00:00", "23:59:59"),
                          new Availability("SATURDAY", "00:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "7",
                      List.of(
                          new Availability("MONDAY", "12:00:00", "23:59:59"),
                          new Availability("TUESDAY", "00:00:00", "23:59:59"),
                          new Availability("WEDNESDAY", "00:00:00", "11:59:59"),
                          new Availability("THURSDAY", "00:00:00", "11:59:59"),
                          new Availability("FRIDAY", "00:00:00", "23:59:59"),
                          new Availability("SATURDAY", "00:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "8",
                      List.of(
                          new Availability("TUESDAY", "00:00:00", "23:59:59"),
                          new Availability("THURSDAY", "12:00:00", "23:59:59"),
                          new Availability("FRIDAY", "00:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "9",
                      List.of(
                          new Availability("MONDAY", "00:00:00", "23:59:59"),
                          new Availability("TUESDAY", "00:00:00", "11:59:59"),
                          new Availability("WEDNESDAY", "00:00:00", "23:59:59"),
                          new Availability("THURSDAY", "00:00:00", "23:59:59"),
                          new Availability("SATURDAY", "00:00:00", "23:59:59"),
                          new Availability("SUNDAY", "00:00:00", "23:59:59"))),
                  new Drones(
                      "10",
                      List.of(
                          new Availability("MONDAY", "12:00:00", "23:59:59"),
                          new Availability("TUESDAY", "00:00:00", "23:59:59"),
                          new Availability("FRIDAY", "00:00:00", "23:59:59"))))));
}
