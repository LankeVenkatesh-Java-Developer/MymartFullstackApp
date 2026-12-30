import { useEffect, useRef, useState } from 'react'
import { X, Minus, Bot } from 'lucide-react'
import ChatMessage from './ChatMessage'
import ChatInput from './ChatInput'
import { getAssistantResponse } from '../../services/aiAssistantService'

const WELCOME_MESSAGE = {
  role: 'assistant',
  text: "Hi! Welcome to MyMart. I'm your shopping assistant. How can I help you today?",
  timestamp: Date.now(),
}

const SUGGESTED_QUESTIONS = [
  'Help me find products',
  "Show today's offers",
  'Track my order',
  'Help with my shopping cart',
  'Explain return and refund policies',
]

const TypingIndicator = () => (
  <div className="flex justify-start mb-3">
    <div className="bg-secondary-100 dark:bg-secondary-700 rounded-2xl rounded-bl-sm px-4 py-3 flex items-center gap-1">
      {[0, 1, 2].map((i) => (
        <span
          key={i}
          className="w-1.5 h-1.5 rounded-full bg-text-secondary animate-bounce"
          style={{ animationDelay: `${i * 150}ms` }}
        />
      ))}
    </div>
  </div>
)

const ChatWindow = ({ isOpen, isMinimized, onClose, onMinimize }) => {
  const [messages, setMessages] = useState([WELCOME_MESSAGE])
  const [isTyping, setIsTyping] = useState(false)
  const [conversationId, setConversationId] = useState(null)
  const messagesEndRef = useRef(null)

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, isTyping, isMinimized])

  const sendMessage = async (text) => {
    const userMessage = {
      role: 'user',
      text,
      // eslint-disable-next-line react-hooks/purity -- event handler, not render
      timestamp: Date.now(),
    }
    setMessages((prev) => [...prev, userMessage])
    setIsTyping(true)

    try {
      const result = await getAssistantResponse(text, conversationId)
      if (result.conversationId) setConversationId(result.conversationId)
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: result.text,
          products: result.products,
          timestamp: Date.now(),
        },
      ])
    } catch {
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: "Sorry, I'm having trouble responding right now. Please try again later.",
          timestamp: Date.now(),
        },
      ])
    } finally {
      setIsTyping(false)
    }
  }

  if (!isOpen) return null

  return (
    <div
      className={`fixed z-50 flex flex-col bg-surface border border-secondary-200 shadow-2xl rounded-2xl overflow-hidden transition-all duration-200 dark:bg-secondary-800 dark:border-secondary-700 ${
        isMinimized
          ? 'bottom-24 right-4 w-72 h-14'
          : 'bottom-24 right-4 w-[calc(100vw-2rem)] max-w-sm h-[28rem] max-h-[70vh]'
      }`}
      role="dialog"
      aria-label="MyMart AI Assistant"
    >
      {/* Header */}
      <div className="flex items-center justify-between px-4 py-3 bg-primary-600 text-white dark:bg-primary-700 shrink-0">
        <div className="flex items-center gap-2 min-w-0">
          <div className="p-1.5 bg-white/20 rounded-lg shrink-0">
            <Bot className="h-5 w-5" />
          </div>
          <div className="min-w-0">
            <h3 className="font-semibold text-sm truncate">MyMart AI Assistant</h3>
            {!isMinimized && (
              <p className="text-[11px] text-primary-100 flex items-center gap-1">
                <span className="w-1.5 h-1.5 rounded-full bg-accent-400 inline-block" />
                Online · AI powered
              </p>
            )}
          </div>
        </div>
        <div className="flex items-center gap-1 shrink-0">
          <button
            onClick={onMinimize}
            aria-label={isMinimized ? 'Expand chat' : 'Minimize chat'}
            className="p-1.5 rounded-lg hover:bg-white/20 transition-colors"
          >
            <Minus className="h-4 w-4" />
          </button>
          <button
            onClick={onClose}
            aria-label="Close chat"
            className="p-1.5 rounded-lg hover:bg-white/20 transition-colors"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      </div>

      {!isMinimized && (
        <>
          {/* Messages */}
          <div className="flex-1 overflow-y-auto px-4 py-3">
            {messages.map((msg, idx) => (
              <ChatMessage key={idx} message={msg} />
            ))}
            {isTyping && <TypingIndicator />}
            <div ref={messagesEndRef} />
          </div>

          {/* Suggested questions (only before first user message) */}
          {messages.length === 1 && (
            <div className="px-4 pb-2 flex flex-wrap gap-2">
              {SUGGESTED_QUESTIONS.map((q) => (
                <button
                  key={q}
                  onClick={() => sendMessage(q)}
                  className="text-xs px-3 py-1.5 rounded-full border border-secondary-300 text-text-secondary hover:border-primary-500 hover:text-primary-600 transition-colors dark:border-secondary-600 dark:hover:border-primary-400 dark:hover:text-primary-400"
                >
                  {q}
                </button>
              ))}
            </div>
          )}

          {/* Input */}
          <ChatInput onSend={sendMessage} disabled={isTyping} />
        </>
      )}
    </div>
  )
}

export default ChatWindow
