import { Link } from 'react-router-dom'

const formatPrice = (value) =>
  value != null ? `₹${Number(value).toLocaleString('en-IN')}` : ''

const ProductChip = ({ product }) => (
  <Link
    to={`/products/${product.id}`}
    className="flex items-center gap-2 mt-2 p-2 rounded-lg bg-white/60 dark:bg-secondary-800/60 border border-secondary-200 dark:border-secondary-600 hover:border-primary-400 transition-colors"
  >
    {product.primaryImage && (
      <img
        src={product.primaryImage}
        alt={product.name}
        className="w-10 h-10 rounded-md object-cover shrink-0"
      />
    )}
    <div className="min-w-0 flex-1">
      <p className="text-xs font-medium text-text-primary truncate">{product.name}</p>
      <p className="text-xs text-primary-600 dark:text-primary-400 font-semibold">
        {formatPrice(product.price)}
        {product.originalPrice > product.price && (
          <span className="ml-1 text-text-secondary line-through font-normal">
            {formatPrice(product.originalPrice)}
          </span>
        )}
      </p>
    </div>
    {product.rating != null && (
      <span className="text-[10px] text-amber-500 shrink-0">★ {product.rating}</span>
    )}
  </Link>
)

const ChatMessage = ({ message }) => {
  const isUser = message.role === 'user'
  const time = new Date(message.timestamp).toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
  })

  return (
    <div className={`flex ${isUser ? 'justify-end' : 'justify-start'} mb-3`}>
      <div className="max-w-[85%]">
        <div
          className={`px-4 py-2.5 rounded-2xl text-sm leading-relaxed whitespace-pre-wrap break-words ${
            isUser
              ? 'bg-primary-600 text-white rounded-br-sm dark:bg-primary-500'
              : 'bg-secondary-100 text-text-primary rounded-bl-sm dark:bg-secondary-700 dark:text-text-primary'
          }`}
        >
          {message.text}
        </div>
        {!isUser && message.products?.length > 0 && (
          <div className="mt-1 space-y-1">
            {message.products.map((p) => (
              <ProductChip key={p.id} product={p} />
            ))}
          </div>
        )}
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