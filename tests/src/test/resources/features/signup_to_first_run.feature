Feature: Sign up to first run
  A new visitor creates an account and turns meeting notes into action items.
  Rules: R1, R18, R19

  Scenario: A new user signs up, logs in and runs the assistant
    Given a new visitor opens the sign up page
    When they sign up with a new email and the password "Password123"
    And they log in with the same details
    Then the assistant shows 5 free runs left today
    When they run the assistant with the notes "Riya will send the revised design to the client by Friday."
    Then they see 3 action items
    And the assistant shows 4 free runs left today
