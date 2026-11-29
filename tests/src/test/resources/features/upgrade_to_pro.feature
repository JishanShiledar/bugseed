Feature: Upgrade to Pro
  A Free user pays for Pro on the billing page with a test card.
  Rules: R3, R12, R13

  Background:
    Given a logged-in Free user on the billing page

  Scenario: Paying with the success card upgrades the account
    When they pay with the card "4242 4242 4242 4242"
    Then the receipt shows "₹299.00" plus "₹53.82" GST, total "₹352.82"
    And the plan is "PRO" with 200 credits

  Scenario: A declined card changes nothing
    When they try to pay with the card "4000 0000 0000 0002"
    Then they see the billing error "Your card was declined. You were not charged."
    And the plan is "FREE" with 0 credits
