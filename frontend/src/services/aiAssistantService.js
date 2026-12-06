/**
 * AI Assistant Service
 *
 * DEMO MODE: This service currently returns mock responses.
 * To integrate a real backend AI API later, replace the body of
 * `getAssistantResponse` with an HTTP call (e.g. via the existing
 * axios instance in services/api/api.js) without changing any UI code.
 */

const MOCK_RESPONSES = [
  {
    keywords: ['offer', 'deal', 'discount', 'sale', 'today'],
    response: "You can explore our latest offers in the Special Offers section. Look for products with discount badges on the homepage or visit /products?offers=true.",
  },
  {
    keywords: ['find', 'search', 'product', 'electronics', 'buy', 'looking for', 'want'],
    response: "I can help you find products! Browse our categories or use the search bar at the top. For electronics, check the Electronics category on the homepage.",
  },
  {
    keywords: ['track', 'order', 'delivery', 'shipping status'],
    response: "You can track your order through your My Account section. Go to My Orders to see the status of all your purchases.",
  },
  {
    keywords: ['cart', 'basket'],
    response: "Your shopping cart is available from the cart icon in the top navigation. You can review items, update quantities, and proceed to checkout from there.",
  },
  {
    keywords: ['return', 'refund', 'exchange'],
    response: "MyMart supports a 7-day return policy for eligible products. Please check the product-specific return conditions on each product page before purchasing.",
  },
  {
    keywords: ['hello', 'hi', 'hey'],
    response: "Hello! How can I help you shop today? You can ask me about products, offers, orders, returns, or anything else.",
  },
  {
    keywords: ['payment', 'pay', 'card'],
    response: "We support secure payments through multiple methods including cards and UPI. Payment options are available at checkout.",
  },
  {
    keywords: ['help', 'support', 'contact'],
    response: "For assistance, you can reach our support team through the Contact Us page, or ask me about orders, returns, and products anytime.",
  },
]

const DEFAULT_RESPONSE =
  "I'm currently running in demo mode. AI-powered responses will be available soon. In the meantime, try asking about offers, finding products, tracking orders, or our return policy."

const SIMULATED_DELAY_MS = 900

/**
 * Get an assistant response for the given user message.
 * @param {string} message - The user's message
 * @returns {Promise<string>} The assistant's reply
 */
export const getAssistantResponse = async (message) => {
  // Simulate network/processing latency for a realistic chat feel
  await new Promise((resolve) => setTimeout(resolve, SIMULATED_DELAY_MS))

  const lower = message.toLowerCase()
  const match = MOCK_RESPONSES.find((entry) =>
    entry.keywords.some((keyword) => lower.includes(keyword))
  )

  return match ? match.response : DEFAULT_RESPONSE
}

export default {
  getAssistantResponse,
}
