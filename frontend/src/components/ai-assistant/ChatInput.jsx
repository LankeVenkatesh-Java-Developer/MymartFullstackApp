import { useState } from 'react'
import { Send } from 'lucide-react'

const ChatInput = ({ onSend, disabled }) => {
  const [value, setValue] = useState('')

  const handleSubmit = (e) => {
    e.preventDefault()
    const trimmed = value.trim()
    if (!trimmed || disabled) return
    onSend(trimmed)
    setValue('')
  }

  return (
    <form onSubmit={handleSubmit} className="flex items-center gap-2 p-3 border-t border-secondary-200 dark:border-secondary-700">
      <input
        type="text"
        value={value}
        onChange={(e) => setValue(e.target.value)}
        placeholder="Type your message..."
        disabled={disabled}
        className="flex-1 px-3 py-2 text-sm rounded-lg border border-secondary-300 bg-surface text-text-primary placeholder:text-text-secondary focus:outline-none focus:ring-2 focus:ring-primary-500 disabled:opacity-50 dark:bg-secondary-800 dark:border-secondary-600"
      />
      <button
        type="submit"
        disabled={disabled || !value.trim()}
        aria-label="Send message"
        className="p-2 rounded-lg bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50 disabled:cursor-not-allowed transition-colors dark:bg-primary-500 dark:hover:bg-primary-600"
      >
        <Send className="h-4 w-4" />
      </button>
    </form>
  )
}

export default ChatInput
