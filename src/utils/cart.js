const KEY = "hotel-cart-v1";

export function loadCart() {
  try {
    const s = localStorage.getItem(KEY);
    if (!s) return { items: [] };
    const o = JSON.parse(s);
    return { items: Array.isArray(o.items) ? o.items : [] };
  } catch {
    return { items: [] };
  }
}

export function saveCart(cart) {
  localStorage.setItem(KEY, JSON.stringify({ items: cart.items || [] }));
  window.dispatchEvent(new Event("hotel-cart-changed"));
}

export function cartItemCount() {
  return loadCart().items.length;
}

function makeKey(listingId, checkIn, checkOut) {
  return `${listingId}|${checkIn}|${checkOut}`;
}

/**
 * @param {object} item listing_id, listing_name, check_in, check_out, nights, unit_price, line_total
 */
export function addToCart(item) {
  const cart = loadCart();
  const key = makeKey(item.listing_id, item.check_in, item.check_out);
  const next = { ...item, key };
  const i = cart.items.findIndex((x) => x.key === key);
  if (i >= 0) cart.items[i] = next;
  else cart.items.push(next);
  saveCart(cart);
}

export function removeFromCart(key) {
  const cart = loadCart();
  cart.items = cart.items.filter((x) => x.key !== key);
  saveCart(cart);
}

export function clearCart() {
  saveCart({ items: [] });
}
