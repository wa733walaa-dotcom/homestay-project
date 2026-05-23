import client from "./client";

/**
 * Track view/click (requires login). Failures are ignored.
 * @param {number} listingId
 * @param {"view"|"click"} action
 */
export async function trackBehavior(listingId, action) {
  if (!listingId || (action !== "view" && action !== "click")) return;
  if (!localStorage.getItem("token")) return;
  try {
    await client.post("/behavior", {
      listing_id: Number(listingId),
      action,
    });
  } catch {
    /* network or auth */
  }
}
