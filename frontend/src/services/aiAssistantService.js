import api from './api/api'

/**
 * AI Assistant Service
 *
 * Talks to the real backend AI assistant (ai-service via the API gateway).
 * The floating chat widget (ChatWindow) is the single entry point for all
 * AI interactions - this service only adapts the HTTP contract.
 */

/**
 * Send a message to the AI assistant.
 * @param {string} message - The user's message
 * @param {string|null} conversationId - Existing conversation id for memory, or null to start a new one
 * @returns {Promise<{text: string, products: Array, conversationId: string}>}
 */
export const getAssistantResponse = async (message, conversationId = null) => {
  try {
    const response = await api.post('/ai/chat', {
      conversationId: conversationId || null,
      message,
    })
    const payload = response.data?.data || response.data || {}
    return {
      text: payload.message || 'Sorry, I could not generate a response.',
      products: Array.isArray(payload.products) ? payload.products : [],
      conversationId: payload.conversationId || conversationId,
    }
  } catch (error) {
    if (error?.response?.status === 401) {
      return {
        text: 'Please log in to chat with the AI assistant. Your shopping questions, order status and personalized help are available after login.',
        products: [],
        conversationId,
      }
    }
    if (error?.response?.status === 429) {
      return {
        text: error.apiMessage || 'Too many requests. Please wait a minute and try again.',
        products: [],
        conversationId,
      }
    }
    return {
      text: error?.apiMessage || "Sorry, I'm having trouble responding right now. Please try again later.",
      products: [],
      conversationId,
    }
  }
}

export default {
  getAssistantResponse,
}