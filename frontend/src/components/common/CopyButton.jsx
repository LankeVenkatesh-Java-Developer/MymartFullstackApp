import { useState } from 'react'
import { Copy, Check } from 'lucide-react'
import { toast } from 'react-toastify'

const CopyButton = ({ text, className = '' }) => {
  const [copied, setCopied] = useState(false)

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      toast.success('Copied to clipboard!')
      setTimeout(() => setCopied(false), 2000)
    } catch (err) {
      console.error('Failed to copy:', err)
      toast.error('Failed to copy')
    }
  }

  return (
    <button
      onClick={handleCopy}
      className={`p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors ${className}`}
      title="Copy to clipboard"
    >
      {copied ? (
        <Check className="h-4 w-4 text-accent-600" />
      ) : (
        <Copy className="h-4 w-4" />
      )}
    </button>
  )
}

export default CopyButton
