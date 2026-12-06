import { useState } from 'react'
import { Bot } from 'lucide-react'
import ChatWindow from './ChatWindow'

const AIAssistant = () => {
  const [isOpen, setIsOpen] = useState(false)
  const [isMinimized, setIsMinimized] = useState(false)

  const handleToggle = () => {
    if (isOpen) {
      setIsOpen(false)
      setIsMinimized(false)
    } else {
      setIsOpen(true)
      setIsMinimized(false)
    }
  }

  return (
    <>
      {/* Floating Action Button */}
      {!isOpen && (
        <button
          onClick={handleToggle}
          aria-label="Open MyMart AI Assistant"
          className="fixed bottom-5 right-5 z-50 group"
        >
          <span className="absolute right-full mr-3 top-1/2 -translate-y-1/2 whitespace-nowrap bg-secondary-900 text-white text-xs px-3 py-1.5 rounded-lg opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none dark:bg-secondary-700">
            MyMart AI Assistant
          </span>
          <span className="flex items-center justify-center w-14 h-14 rounded-full bg-primary-600 text-white shadow-lg hover:bg-primary-700 hover:scale-105 transition-all duration-200 dark:bg-primary-500 dark:hover:bg-primary-600">
            <Bot className="h-7 w-7" />
          </span>
          <span className="absolute -top-1 -right-1 flex h-3 w-3">
            <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-accent-400 opacity-75" />
            <span className="relative inline-flex rounded-full h-3 w-3 bg-accent-500" />
          </span>
        </button>
      )}

      <ChatWindow
        isOpen={isOpen}
        isMinimized={isMinimized}
        onClose={() => {
          setIsOpen(false)
          setIsMinimized(false)
        }}
        onMinimize={() => setIsMinimized((prev) => !prev)}
      />
    </>
  )
}

export default AIAssistant
