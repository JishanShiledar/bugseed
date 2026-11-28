// Spec section 7: testability hooks work only when TEST_MODE=true (local and CI).
// On the live site TEST_MODE is "false", so the hooks are ignored and
// /api/test/* answers 404, as if those endpoints did not exist.
export function isTestMode(): boolean {
  return process.env.TEST_MODE === "true";
}
