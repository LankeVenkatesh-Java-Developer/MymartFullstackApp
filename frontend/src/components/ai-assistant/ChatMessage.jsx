const ChatMessage = ({ message }) => {
  const isUser = message.role === 'user'
  const time = new Date(message.timestamp).toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
  })

  return (
    <div className={`flex ${isUser ? 'justify-end' : 'justify-start'} mb-3`}>
      <div className="max-w-[80%]">
        <div
          className={`px-4 py-2.5 rounded-2xl text-sm leading-relaxed whitespace-pre-wrap break-words ${
            isUser
              ? 'bg-primary-600 text-white rounded-br-sm dark:bg-primary-500'
              : 'bg-secondary-100 text-text-primary rounded-bl-sm dark:bg-secondary-700 dark:text-text-primary'
          }`}
        >
          {message.text}
        </div>
        <p
          className={`text-[10px] mt-1 px-1 text-text-secondary ${
            isUser ? 'text-right' : 'text-left'
          }`}
        >
          {time}
        </p>
      </div>
    </div>
  )
}

export default ChatMessage
