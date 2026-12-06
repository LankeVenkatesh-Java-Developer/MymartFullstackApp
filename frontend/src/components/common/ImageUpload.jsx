import { useState } from 'react'
import { Upload, X } from 'lucide-react'

const ImageUpload = ({ value, onChange, multiple = false, className = '' }) => {
  const [preview, setPreview] = useState(value)

  const handleFileChange = (e) => {
    const file = e.target.files[0]
    if (file) {
      const reader = new FileReader()
      reader.onloadend = () => {
        setPreview(reader.result)
        onChange(reader.result)
      }
      reader.readAsDataURL(file)
    }
  }

  const handleRemove = () => {
    setPreview(null)
    onChange('')
  }

  return (
    <div className={className}>
      {preview ? (
        <div className="relative inline-block">
          <img
            src={preview}
            alt="Preview"
            className="w-32 h-32 object-cover rounded-lg border border-secondary-200 dark:border-secondary-700"
          />
          <button
            onClick={handleRemove}
            className="absolute -top-2 -right-2 bg-error text-white rounded-full p-1 hover:bg-error/80"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      ) : (
        <label className="flex flex-col items-center justify-center w-32 h-32 border-2 border-dashed border-secondary-300 dark:border-secondary-600 rounded-lg cursor-pointer hover:border-primary-500 dark:hover:border-primary-400 transition-colors">
          <Upload className="h-8 w-8 text-text-secondary mb-2" />
          <span className="text-sm text-text-secondary">Upload Image</span>
          <input
            type="file"
            accept="image/*"
            onChange={handleFileChange}
            className="hidden"
            multiple={multiple}
          />
        </label>
      )}
    </div>
  )
}

export default ImageUpload
