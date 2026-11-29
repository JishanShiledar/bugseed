Feature: Free daily limit
  Free users get 5 successful runs per day. The day starts at 00:00 IST.
  Rules: R1, R2, R8

  Scenario: The 6th run is refused until midnight IST
    Given a Free user
    When they make 5 runs at "2026-12-10 09:00" IST
    Then a run at "2026-12-10 23:59" IST is refused with status 429 and code "DAILY_LIMIT_REACHED"
    And a run at "2026-12-11 00:00" IST succeeds with 4 free runs left
