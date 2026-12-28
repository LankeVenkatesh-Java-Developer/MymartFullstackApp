import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { createProduct, updateProduct, fetchProductById } from '../../store/slices/productsSlice'
import { categoryService } from '../../services/api/categoryService'
import { unwrap } from '../../utils/apiMappers'
import { ArrowLeft, Save, X, Loader2, Upload, Star } from 'lucide-react'
import { productService } from '../../services/api/productService'
import { toast } from 'react-toastify'

const ProductForm = () => {
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const { id } = useParams()
  const { selectedProduct, loading } = useSelector(state => state.products)
  const [categoryOptions, setCategoryOptions] = useState([])
  const isEditing = !!id

  const [formData, setFormData] = useState({
    name: '',
    description: '',
    shortDescription: '',
    sku: '',
    categoryId: '',
    brand: '',
    taxPercent: '',
    weight: '',
    dimensions: '',
    price: '',
    originalPrice: '',
    stockQuantity: '',
    minStockLevel: '',
    images: [],
    primaryImage: '',
    specifications: {},
    status: 'ACTIVE',
    featured: false,
    trending: false,
    bestSeller: false,
    latest: false,
  })

  const [specifications, setSpecifications] = useState({ key: '', value: '' })
  const [imageUrl, setImageUrl] = useState('')
  const [uploadingImages, setUploadingImages] = useState(false)

  useEffect(() => {
    categoryService.getCategoryOptions()
      .then(res => {
        const list = (unwrap(res) || []).filter(c => c.status === 'ACTIVE')
        const nameById = new Map(list.map(c => [c.id, c.name]))
        setCategoryOptions(list.map(c => ({
          ...c,
          parentName: c.parentId ? nameById.get(c.parentId) || '' : '',
        })))
      })
      .catch(() => setCategoryOptions([]))
  }, [])

  useEffect(() => {
    if (isEditing && id) {
      dispatch(fetchProductById(id))
    }
  }, [dispatch, id, isEditing])

  useEffect(() => {
    if (isEditing && selectedProduct) {
      void Promise.resolve().then(() => setFormData({
        name: selectedProduct.name || '',
        description: selectedProduct.description || '',
        shortDescription: selectedProduct.shortDescription || '',
        sku: selectedProduct.sku || '',
        categoryId: selectedProduct.categoryId?.toString() || '',
        brand: selectedProduct.brand || '',
        taxPercent: selectedProduct.taxPercent?.toString() || '',
        weight: selectedProduct.weight?.toString() || '',
        dimensions: selectedProduct.dimensions || '',
        price: selectedProduct.price?.toString() || '',
        originalPrice: selectedProduct.originalPrice?.toString() || '',
        stockQuantity: selectedProduct.stockQuantity?.toString() || '',
        minStockLevel: selectedProduct.minStockLevel?.toString() || '',
        images: selectedProduct.images || [],
        primaryImage: selectedProduct.primaryImage || selectedProduct.images?.[0] || '',
        specifications: selectedProduct.specifications || {},
        status: selectedProduct.status || 'ACTIVE',
        featured: selectedProduct.featured || false,
        trending: selectedProduct.trending || false,
        bestSeller: selectedProduct.bestSeller || false,
        latest: selectedProduct.latest || false,
      }))
    }
  }, [isEditing, selectedProduct])

  const handleInputChange = (e) => {
    const { name, value, type, checked } = e.target
    setFormData(prev => ({ 
      ...prev, 
      [name]: type === 'checkbox' ? checked : value 
    }))
  }

  const handleSpecificationChange = (e) => {
    const { name, value } = e.target
    setSpecifications(prev => ({ ...prev, [name]: value }))
  }

  const addSpecification = () => {
    if (specifications.key && specifications.value) {
      setFormData(prev => ({
        ...prev,
        specifications: {
          ...prev.specifications,
          [specifications.key]: specifications.value
        }
      }))
      setSpecifications({ key: '', value: '' })
    }
  }

  const removeSpecification = (key) => {
    setFormData(prev => ({
      ...prev,
      specifications: Object.fromEntries(
        Object.entries(prev.specifications).filter(([k]) => k !== key)
      )
    }))
  }

  const addImage = () => {
    const url = imageUrl.trim()
    if (url && !formData.images.includes(url)) {
      setFormData(prev => ({
        ...prev,
        images: [...prev.images, url],
        primaryImage: prev.primaryImage || url,
      }))
      setImageUrl('')
    }
  }

  const handleImageFiles = async (e) => {
    const files = Array.from(e.target.files || [])
    if (!files.length) return
    setUploadingImages(true)
    try {
      const uploaded = []
      for (const file of files) {
        const res = await productService.uploadImage(file, 'products')
        const data = res?.data
        const url = Array.isArray(data) ? data[0] : (typeof data === 'string' ? data : data?.url)
        if (url) uploaded.push(url)
      }
      if (uploaded.length) {
        setFormData(prev => {
          const images = [...prev.images]
          uploaded.forEach(url => { if (!images.includes(url)) images.push(url) })
          return { ...prev, images, primaryImage: prev.primaryImage || images[0] }
        })
        toast.success(`${uploaded.length} image(s) uploaded`)
      }
    } catch (err) {
      toast.error(err.apiMessage || err.message || 'Failed to upload images')
    } finally {
      setUploadingImages(false)
      e.target.value = ''
    }
  }

  const setPrimaryImage = (url) => {
    setFormData(prev => ({ ...prev, primaryImage: url }))
  }

  const removeImage = (index) => {
    setFormData(prev => {
      const removed = prev.images[index]
      const images = prev.images.filter((_, i) => i !== index)
      return {
        ...prev,
        images,
        primaryImage: prev.primaryImage === removed ? (images[0] || '') : prev.primaryImage,
      }
    })
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    
    const productData = {
      ...formData,
      price: parseFloat(formData.price),
      originalPrice: formData.originalPrice ? parseFloat(formData.originalPrice) : null,
      stockQuantity: parseInt(formData.stockQuantity),
      minStockLevel: formData.minStockLevel ? parseInt(formData.minStockLevel) : 0,
      taxPercent: formData.taxPercent ? parseFloat(formData.taxPercent) : null,
      weight: formData.weight ? parseFloat(formData.weight) : null,
      categoryId: parseInt(formData.categoryId),
      primaryImage: formData.primaryImage || formData.images[0] || null,
    }

    try {
      if (isEditing) {
        await dispatch(updateProduct({ id: parseInt(id), productData })).unwrap()
        toast.success('Product updated successfully')
      } else {
        await dispatch(createProduct(productData)).unwrap()
        toast.success('Product created successfully')
      }
      navigate('/admin/products')
    } catch (err) {
      toast.error(err.message || 'Failed to save product')
    }
  }

  if (loading && isEditing) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-8 w-8 animate-spin text-primary-600" />
      </div>
    )
  }

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <div className="flex items-center space-x-4">
          <button
            onClick={() => navigate('/admin/products')}
            className="p-2 text-text-secondary hover:text-text-primary"
          >
            <ArrowLeft className="h-6 w-6" />
          </button>
          <div>
            <h1 className="text-3xl font-bold text-text-primary">
              {isEditing ? 'Edit Product' : 'Add New Product'}
            </h1>
            <p className="text-text-secondary mt-1">
              {isEditing ? 'Update product information' : 'Create a new product listing'}
            </p>
          </div>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="space-y-6">
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Main Form */}
          <div className="lg:col-span-2 space-y-6">
            {/* Basic Information */}
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4">Basic Information</h2>
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Product Name *
                  </label>
                  <input
                    type="text"
                    name="name"
                    value={formData.name}
                    onChange={handleInputChange}
                    required
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Description *
                  </label>
                  <textarea
                    name="description"
                    value={formData.description}
                    onChange={handleInputChange}
                    required
                    rows={4}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Short Description
                  </label>
                  <input
                    type="text"
                    name="shortDescription"
                    value={formData.shortDescription}
                    onChange={handleInputChange}
                    maxLength={500}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-sm font-medium text-text-primary mb-1">
                      SKU *
                    </label>
                    <input
                      type="text"
                      name="sku"
                      value={formData.sku}
                      onChange={handleInputChange}
                      required
                      className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-text-primary mb-1">
                      Brand *
                    </label>
                    <input
                      type="text"
                      name="brand"
                      value={formData.brand}
                      onChange={handleInputChange}
                      required
                      className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Category *
                  </label>
                  <select
                    name="categoryId"
                    value={formData.categoryId}
                    onChange={handleInputChange}
                    required
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  >
                    <option value="">Select Category</option>
                    {categoryOptions.map((category) => (
                      <option key={category.id} value={category.id}>
                        {category.parentName ? `${category.parentName} / ${category.name}` : category.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </div>

            {/* Pricing & Stock */}
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4">Pricing & Stock</h2>
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Price (₹) *
                  </label>
                  <input
                    type="number"
                    name="price"
                    value={formData.price}
                    onChange={handleInputChange}
                    required
                    min="0"
                    step="0.01"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Original Price (₹)
                  </label>
                  <input
                    type="number"
                    name="originalPrice"
                    value={formData.originalPrice}
                    onChange={handleInputChange}
                    min="0"
                    step="0.01"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Stock Quantity *
                  </label>
                  <input
                    type="number"
                    name="stockQuantity"
                    value={formData.stockQuantity}
                    onChange={handleInputChange}
                    required
                    min="0"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-4 gap-4 mt-4">
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Tax / GST (%)
                  </label>
                  <input
                    type="number"
                    name="taxPercent"
                    value={formData.taxPercent}
                    onChange={handleInputChange}
                    min="0"
                    max="100"
                    step="0.01"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Weight
                  </label>
                  <input
                    type="number"
                    name="weight"
                    value={formData.weight}
                    onChange={handleInputChange}
                    min="0"
                    step="0.001"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Dimensions
                  </label>
                  <input
                    type="text"
                    name="dimensions"
                    value={formData.dimensions}
                    onChange={handleInputChange}
                    placeholder="e.g. 10 x 5 x 2 cm"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-text-primary mb-1">
                    Min Stock Level
                  </label>
                  <input
                    type="number"
                    name="minStockLevel"
                    value={formData.minStockLevel}
                    onChange={handleInputChange}
                    min="0"
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                </div>
              </div>
              {formData.price && formData.originalPrice && (
                <div className="mt-4 p-3 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                  <p className="text-sm text-text-secondary">
                    Discount: {Math.round(((parseFloat(formData.originalPrice) - parseFloat(formData.price)) / parseFloat(formData.originalPrice)) * 100)}%
                  </p>
                </div>
              )}
            </div>

            {/* Specifications */}
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4">Specifications</h2>
              <div className="space-y-4">
                <div className="flex space-x-2">
                  <input
                    type="text"
                    name="key"
                    value={specifications.key}
                    onChange={handleSpecificationChange}
                    placeholder="Specification name"
                    className="flex-1 px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                  <input
                    type="text"
                    name="value"
                    value={specifications.value}
                    onChange={handleSpecificationChange}
                    placeholder="Specification value"
                    className="flex-1 px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                  <button
                    type="button"
                    onClick={addSpecification}
                    className="btn-primary px-4"
                  >
                    Add
                  </button>
                </div>
                
                {Object.keys(formData.specifications).length > 0 && (
                  <div className="space-y-2">
                    {Object.entries(formData.specifications).map(([key, value]) => (
                      <div key={key} className="flex items-center justify-between p-3 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                        <div>
                          <span className="font-medium text-text-primary">{key}:</span>
                          <span className="ml-2 text-text-secondary">{value}</span>
                        </div>
                        <button
                          type="button"
                          onClick={() => removeSpecification(key)}
                          className="text-error hover:text-error/80"
                        >
                          <X className="h-4 w-4" />
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* Sidebar */}
          <div className="space-y-6">
            {/* Images */}
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4">Product Images</h2>
              <div className="space-y-4">
                <label className={`btn-outline w-full flex items-center justify-center ${uploadingImages ? 'opacity-50 pointer-events-none' : 'cursor-pointer'}`}>
                  <Upload className="h-4 w-4 mr-2" />
                  {uploadingImages ? 'Uploading...' : 'Upload Images'}
                  <input
                    type="file"
                    accept="image/jpeg,image/png,image/webp,image/gif"
                    multiple
                    onChange={handleImageFiles}
                    className="hidden"
                  />
                </label>
                <div className="flex space-x-2">
                  <input
                    type="url"
                    value={imageUrl}
                    onChange={(e) => setImageUrl(e.target.value)}
                    placeholder="Image URL"
                    className="flex-1 px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                  <button
                    type="button"
                    onClick={addImage}
                    className="btn-primary px-4"
                  >
                    Add
                  </button>
                </div>
                
                {formData.images.length > 0 && (
                  <div className="grid grid-cols-2 gap-2">
                    {formData.images.map((image, index) => {
                      const isPrimary = formData.primaryImage === image || (!formData.primaryImage && index === 0)
                      return (
                        <div key={`${image}-${index}`} className="relative group">
                          <img
                            src={image}
                            alt={`Product ${index + 1}`}
                            className={`w-full h-24 object-cover rounded-lg border-2 ${isPrimary ? 'border-primary-500' : 'border-transparent'}`}
                          />
                          {isPrimary && (
                            <span className="absolute bottom-1 left-1 inline-flex items-center px-1.5 py-0.5 rounded bg-primary-600 text-white text-[10px]">
                              <Star className="h-3 w-3 mr-1" /> Primary
                            </span>
                          )}
                          <div className="absolute top-1 right-1 flex space-x-1 opacity-0 group-hover:opacity-100 transition-opacity">
                            {!isPrimary && (
                              <button
                                type="button"
                                onClick={() => setPrimaryImage(image)}
                                className="p-1 bg-surface text-text-primary rounded-full shadow"
                                title="Set as primary"
                              >
                                <Star className="h-3 w-3" />
                              </button>
                            )}
                            <button
                              type="button"
                              onClick={() => removeImage(index)}
                              className="p-1 bg-error text-white rounded-full"
                            >
                              <X className="h-3 w-3" />
                            </button>
                          </div>
                        </div>
                      )
                    })}
                  </div>
                )}
              </div>
            </div>

            {/* Status */}
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4">Status</h2>
              <select
                name="status"
                value={formData.status}
                onChange={handleInputChange}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
              >
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>

            {/* Product Flags */}
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4">Product Flags</h2>
              <div className="space-y-3">
                <label className="flex items-center">
                  <input
                    type="checkbox"
                    name="featured"
                    checked={formData.featured}
                    onChange={handleInputChange}
                    className="mr-2"
                  />
                  <span className="text-sm text-text-primary">Featured Product</span>
                </label>
                <label className="flex items-center">
                  <input
                    type="checkbox"
                    name="trending"
                    checked={formData.trending}
                    onChange={handleInputChange}
                    className="mr-2"
                  />
                  <span className="text-sm text-text-primary">Trending Product</span>
                </label>
                <label className="flex items-center">
                  <input
                    type="checkbox"
                    name="bestSeller"
                    checked={formData.bestSeller}
                    onChange={handleInputChange}
                    className="mr-2"
                  />
                  <span className="text-sm text-text-primary">Best Seller</span>
                </label>
                <label className="flex items-center">
                  <input
                    type="checkbox"
                    name="latest"
                    checked={formData.latest}
                    onChange={handleInputChange}
                    className="mr-2"
                  />
                  <span className="text-sm text-text-primary">Latest Arrival</span>
                </label>
              </div>
            </div>

            {/* Submit */}
            <div className="card p-6">
              <button
                type="submit"
                disabled={loading}
                className="w-full btn-primary flex items-center justify-center disabled:opacity-50"
              >
                {loading ? (
                  <Loader2 className="h-4 w-4 mr-2 animate-spin" />
                ) : (
                  <Save className="h-4 w-4 mr-2" />
                )}
                {loading ? 'Saving...' : (isEditing ? 'Update Product' : 'Create Product')}
              </button>
            </div>
          </div>
        </div>
      </form>
    </div>
  )
}

export default ProductForm
