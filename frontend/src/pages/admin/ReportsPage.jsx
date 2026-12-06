import { useState } from 'react'
import { reportService } from '../../services/api/reportService'
import { unwrap } from '../../utils/apiMappers'
import { Download, FileText, Calendar, Filter, Loader2 } from 'lucide-react'
import { toast } from 'react-toastify'

const ReportsPage = () => {
  const [reportType, setReportType] = useState('products')
  const [dateRange, setDateRange] = useState({ start: '', end: '' })
  const [isGenerating, setIsGenerating] = useState(false)

  const reportTypes = [
    { id: 'products', name: 'Product Report', description: 'All products with details' },
    { id: 'categories', name: 'Category Report', description: 'Category-wise product distribution' },
    { id: 'customers', name: 'Customer Report', description: 'Customer registration and activity' },
    { id: 'orders', name: 'Order Report', description: 'Order history and status' },
    { id: 'sales', name: 'Revenue Report', description: 'Revenue analysis and trends' },
    { id: 'inventory', name: 'Inventory Report', description: 'Stock levels and alerts' },
  ]

  const buildParams = () => {
    const params = {}
    if (dateRange.start) params.startDate = `${dateRange.start}T00:00:00`
    if (dateRange.end) params.endDate = `${dateRange.end}T23:59:59`
    return params
  }

  const generateReport = async () => {
    setIsGenerating(true)
    try {
      const params = buildParams()
      const blob = await reportService.downloadReport(reportType, params)
      const url = window.URL.createObjectURL(new Blob([blob], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
      }))
      const link = document.createElement('a')
      link.href = url
      link.download = `${reportType}_report.xlsx`
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.URL.revokeObjectURL(url)
      toast.success('Report downloaded successfully')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to generate report')
    } finally {
      setIsGenerating(false)
    }
  }

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-3xl font-bold text-text-primary">Reports</h1>
        <p className="text-text-secondary mt-1">Generate and download business reports</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Report Selection */}
        <div className="lg:col-span-2">
          <div className="card p-6">
            <h2 className="text-xl font-bold text-text-primary mb-4">Select Report Type</h2>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {reportTypes.map((type) => (
                <label
                  key={type.id}
                  className={`block p-4 border-2 rounded-lg cursor-pointer transition-colors ${
                    reportType === type.id
                      ? 'border-primary-600 bg-primary-50 dark:border-primary-500 dark:bg-primary-900/20'
                      : 'border-secondary-200 dark:border-secondary-700 hover:border-secondary-300 dark:hover:border-secondary-600'
                  }`}
                >
                  <div className="flex items-start">
                    <input
                      type="radio"
                      name="reportType"
                      value={type.id}
                      checked={reportType === type.id}
                      onChange={(e) => setReportType(e.target.value)}
                      className="mt-1 mr-3"
                    />
                    <div>
                      <h3 className="font-semibold text-text-primary">{type.name}</h3>
                      <p className="text-sm text-text-secondary mt-1">{type.description}</p>
                    </div>
                  </div>
                </label>
              ))}
            </div>
          </div>
        </div>

        {/* Report Options */}
        <div className="lg:col-span-1">
          <div className="card p-6 sticky top-24">
            <h2 className="text-xl font-bold text-text-primary mb-4">Report Options</h2>

            <div className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-text-primary mb-2">
                  <Calendar className="h-4 w-4 inline mr-1" />
                  Date Range (Optional)
                </label>
                <div className="space-y-2">
                  <input
                    type="date"
                    value={dateRange.start}
                    onChange={(e) => setDateRange(prev => ({ ...prev, start: e.target.value }))}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                    placeholder="Start Date"
                  />
                  <input
                    type="date"
                    value={dateRange.end}
                    onChange={(e) => setDateRange(prev => ({ ...prev, end: e.target.value }))}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                    placeholder="End Date"
                  />
                </div>
              </div>

              <div>
                <label className="block text-sm font-medium text-text-primary mb-2">
                  <Filter className="h-4 w-4 inline mr-1" />
                  Additional Filters
                </label>
                <p className="text-sm text-text-secondary">
                  Filters will be applied based on the selected report type.
                </p>
              </div>

              <button
                onClick={generateReport}
                disabled={isGenerating}
                className="w-full btn-primary flex items-center justify-center disabled:opacity-50 disabled:cursor-not-allowed"
              >
                {isGenerating ? (
                  <>
                    <Loader2 className="animate-spin rounded-full h-4 w-4 border-b-2 border-white mr-2"></Loader2>
                    Generating...
                  </>
                ) : (
                  <>
                    <Download className="h-4 w-4 mr-2" />
                    Generate & Download Report
                  </>
                )}
              </button>

              <div className="p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                <h3 className="font-semibold text-text-primary mb-2 flex items-center">
                  <FileText className="h-4 w-4 mr-2" />
                  Report Info
                </h3>
                <p className="text-sm text-text-secondary">
                  Reports are generated in Excel format (.xlsx) and include all relevant data based on your selections.
                </p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}

export default ReportsPage
