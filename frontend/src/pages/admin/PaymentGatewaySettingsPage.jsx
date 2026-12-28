import { useState, useEffect } from 'react'
import { paymentGatewayService } from '../../services/api/paymentGatewayService'
import { unwrap } from '../../utils/apiMappers'
import {
  CreditCard, Save, Loader2, CheckCircle2, XCircle, Wifi,
  Eye, EyeOff, Power, History, AlertTriangle
} from 'lucide-react'
import { toast } from 'react-toastify'

const EMPTY_FORM = {
  environment: 'TEST',
  keyId: '',
  keySecret: '',
  webhookSecret: '',
  currency: 'INR',
  enabled: false,
  paymentDescription: 'Payment for order',
  enableUpi: true,
  enableCards: true,
  enableNetbanking: true,
  enableWallets: true,
  enableCod: false,
  minTransactionAmount: 1,
  maxTransactionAmount: 1000000,
}

const PaymentGatewaySettingsPage = () => {
  const [form, setForm] = useState(EMPTY_FORM)
  const [meta, setMeta] = useState({ configured: false, keySecretSet: false, webhookSecretSet: false, updatedAt: null, updatedBy: null })
  const [auditHistory, setAuditHistory] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [testing, setTesting] = useState(false)
  const [toggling, setToggling] = useState(false)
  const [showKeySecret, setShowKeySecret] = useState(false)
  const [showWebhookSecret, setShowWebhookSecret] = useState(false)
  const [testResult, setTestResult] = useState(null)

  const loadSettings = async () => {
    setLoading(true)
    try {
      const res = await paymentGatewayService.getSettings()
      const data = unwrap(res) || {}
      setForm({
        environment: data.environment || 'TEST',
        keyId: data.keyId || '',
        keySecret: '',
        webhookSecret: '',
        currency: data.currency || 'INR',
        enabled: data.enabled ?? false,
        paymentDescription: data.paymentDescription || 'Payment for order',
        enableUpi: data.enableUpi ?? true,
        enableCards: data.enableCards ?? true,
        enableNetbanking: data.enableNetbanking ?? true,
        enableWallets: data.enableWallets ?? true,
        enableCod: data.enableCod ?? false,
        minTransactionAmount: data.minTransactionAmount ?? 1,
        maxTransactionAmount: data.maxTransactionAmount ?? 1000000,
      })
      setMeta({
        configured: !!data.configured,
        keySecretSet: !!data.keySecretSet,
        webhookSecretSet: !!data.webhookSecretSet,
        updatedAt: data.updatedAt,
        updatedBy: data.updatedBy,
      })
      setAuditHistory(data.auditHistory || [])
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load payment gateway settings')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void Promise.resolve().then(loadSettings)
  }, [])

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target
    setForm(prev => ({ ...prev, [name]: type === 'checkbox' ? checked : value }))
  }

  const validate = () => {
    if (!form.keyId.trim() && !meta.configured) return 'Razorpay Key ID is required'
    if (!meta.keySecretSet && !form.keySecret) return 'Razorpay Key Secret is required for initial configuration'
    if (!form.currency.trim()) return 'Currency is required'
    if (Number(form.minTransactionAmount) <= 0) return 'Minimum transaction amount must be positive'
    if (Number(form.maxTransactionAmount) <= Number(form.minTransactionAmount)) return 'Maximum amount must be greater than minimum amount'
    return null
  }

  const handleSave = async (e) => {
    e.preventDefault()
    const error = validate()
    if (error) {
      toast.error(error)
      return
    }
    setSaving(true)
    try {
      const payload = {
        ...form,
        minTransactionAmount: Number(form.minTransactionAmount),
        maxTransactionAmount: Number(form.maxTransactionAmount),
      }
      if (!payload.keySecret) delete payload.keySecret
      if (!payload.webhookSecret) delete payload.webhookSecret
      const res = await paymentGatewayService.saveSettings(payload)
      const data = unwrap(res)
      setMeta(prev => ({
        ...prev,
        configured: data?.configured ?? true,
        keySecretSet: data?.keySecretSet ?? prev.keySecretSet,
        webhookSecretSet: data?.webhookSecretSet ?? prev.webhookSecretSet,
        updatedAt: data?.updatedAt,
        updatedBy: data?.updatedBy,
      }))
      setAuditHistory(data?.auditHistory || [])
      setForm(prev => ({ ...prev, keySecret: '', webhookSecret: '' }))
      toast.success('Payment gateway settings saved successfully')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to save payment gateway settings')
    } finally {
      setSaving(false)
    }
  }

  const handleToggle = async () => {
    setToggling(true)
    try {
      const res = await paymentGatewayService.toggleGateway(!form.enabled)
      const data = unwrap(res)
      setForm(prev => ({ ...prev, enabled: data?.enabled ?? !prev.enabled }))
      setMeta(prev => ({ ...prev, updatedAt: data?.updatedAt, updatedBy: data?.updatedBy }))
      toast.success(`Razorpay gateway ${form.enabled ? 'disabled' : 'enabled'}`)
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to toggle gateway')
    } finally {
      setToggling(false)
    }
  }

  const handleTest = async () => {
    setTesting(true)
    setTestResult(null)
    try {
      const res = await paymentGatewayService.testConnection()
      const data = unwrap(res)
      setTestResult(data)
      if (data?.success) {
        toast.success(data.message || 'Connection successful')
      } else {
        toast.error(data?.message || 'Connection failed')
      }
    } catch (err) {
      setTestResult({ success: false, message: err.apiMessage || 'Connection test failed' })
      toast.error(err.apiMessage || 'Connection test failed')
    } finally {
      setTesting(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-8 w-8 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  return (
    <div className="max-w-4xl">
      <div className="mb-8 flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold text-text-primary flex items-center">
            <CreditCard className="h-8 w-8 mr-3 text-primary-600 dark:text-primary-400" />
            Payment Gateway
          </h1>
          <p className="text-text-secondary mt-1">Configure Razorpay payment gateway settings</p>
        </div>
        <button
          onClick={handleToggle}
          disabled={toggling || !meta.configured}
          className={`flex items-center px-4 py-2 rounded-lg font-medium transition-colors ${
            form.enabled
              ? 'bg-error text-white hover:bg-error/90'
              : 'bg-accent-600 text-white hover:bg-accent-700 dark:bg-accent-500'
          } disabled:opacity-50`}
        >
          {toggling ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : <Power className="h-4 w-4 mr-2" />}
          {form.enabled ? 'Disable Gateway' : 'Enable Gateway'}
        </button>
      </div>

      {!meta.configured && (
        <div className="mb-6 p-4 bg-warning/10 border border-warning/30 rounded-lg flex items-start">
          <AlertTriangle className="h-5 w-5 text-warning mr-3 mt-0.5 flex-shrink-0" />
          <p className="text-sm text-text-primary">
            Razorpay is not configured yet. Enter your Key ID and Key Secret below and save to activate online payments.
          </p>
        </div>
      )}

      <form onSubmit={handleSave} className="space-y-6">
        {/* Gateway Status Card */}
        <div className="card p-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4">Gateway Status</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">Payment Gateway</label>
              <div className="px-3 py-2 bg-secondary-100 dark:bg-secondary-800 rounded-lg text-text-primary font-medium">Razorpay</div>
            </div>
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">Status</label>
              <div className={`px-3 py-2 rounded-lg font-medium ${form.enabled ? 'bg-accent-100 text-accent-800 dark:bg-accent-900 dark:text-accent-200' : 'bg-secondary-100 text-text-secondary dark:bg-secondary-800'}`}>
                {form.enabled ? 'Enabled' : 'Disabled'}
              </div>
            </div>
            <div>
              <label htmlFor="environment" className="block text-sm font-medium text-text-secondary mb-1">Environment</label>
              <select
                id="environment"
                name="environment"
                value={form.environment}
                onChange={handleChange}
                className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
              >
                <option value="TEST">TEST</option>
                <option value="LIVE">LIVE</option>
              </select>
            </div>
          </div>
        </div>

        {/* Credentials Card */}
        <div className="card p-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4">API Credentials</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label htmlFor="keyId" className="block text-sm font-medium text-text-secondary mb-1">Razorpay Key ID</label>
              <input
                id="keyId"
                name="keyId"
                type="text"
                value={form.keyId}
                onChange={handleChange}
                placeholder="rzp_test_xxxxxxxxxxxx"
                className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
              />
            </div>
            <div>
              <label htmlFor="keySecret" className="block text-sm font-medium text-text-secondary mb-1">
                Razorpay Key Secret {meta.keySecretSet && <span className="text-accent-600 dark:text-accent-400">(saved)</span>}
              </label>
              <div className="relative">
                <input
                  id="keySecret"
                  name="keySecret"
                  type={showKeySecret ? 'text' : 'password'}
                  value={form.keySecret}
                  onChange={handleChange}
                  placeholder={meta.keySecretSet ? '•••••••••••• (leave blank to keep)' : 'Enter key secret'}
                  className="w-full px-3 py-2 pr-10 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
                />
                <button
                  type="button"
                  onClick={() => setShowKeySecret(!showKeySecret)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-text-secondary hover:text-text-primary"
                >
                  {showKeySecret ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>
            <div className="md:col-span-2">
              <label htmlFor="webhookSecret" className="block text-sm font-medium text-text-secondary mb-1">
                Webhook Secret {meta.webhookSecretSet && <span className="text-accent-600 dark:text-accent-400">(saved)</span>}
              </label>
              <div className="relative">
                <input
                  id="webhookSecret"
                  name="webhookSecret"
                  type={showWebhookSecret ? 'text' : 'password'}
                  value={form.webhookSecret}
                  onChange={handleChange}
                  placeholder={meta.webhookSecretSet ? '•••••••••••• (leave blank to keep)' : 'Webhook secret from Razorpay dashboard'}
                  className="w-full px-3 py-2 pr-10 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
                />
                <button
                  type="button"
                  onClick={() => setShowWebhookSecret(!showWebhookSecret)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-text-secondary hover:text-text-primary"
                >
                  {showWebhookSecret ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              <p className="text-xs text-text-secondary mt-1">
                Configure webhook URL: <code className="bg-secondary-100 dark:bg-secondary-800 px-1 rounded">/api/webhooks/razorpay</code> in your Razorpay dashboard.
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3 mt-4">
            <button
              type="button"
              onClick={handleTest}
              disabled={testing || !meta.configured}
              className="btn-outline flex items-center disabled:opacity-50"
            >
              {testing ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : <Wifi className="h-4 w-4 mr-2" />}
              Test Connection
            </button>
            {testResult && (
              <span className={`flex items-center text-sm ${testResult.success ? 'text-accent-600 dark:text-accent-400' : 'text-error'}`}>
                {testResult.success ? <CheckCircle2 className="h-4 w-4 mr-1" /> : <XCircle className="h-4 w-4 mr-1" />}
                {testResult.message}
              </span>
            )}
          </div>
        </div>

        {/* Payment Options Card */}
        <div className="card p-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4">Payment Options</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label htmlFor="currency" className="block text-sm font-medium text-text-secondary mb-1">Currency</label>
              <select
                id="currency"
                name="currency"
                value={form.currency}
                onChange={handleChange}
                className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
              >
                <option value="INR">INR (₹)</option>
                <option value="USD">USD ($)</option>
                <option value="EUR">EUR (€)</option>
              </select>
            </div>
            <div>
              <label htmlFor="paymentDescription" className="block text-sm font-medium text-text-secondary mb-1">Payment Description</label>
              <input
                id="paymentDescription"
                name="paymentDescription"
                type="text"
                value={form.paymentDescription}
                onChange={handleChange}
                className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
              />
            </div>
            <div>
              <label htmlFor="minTransactionAmount" className="block text-sm font-medium text-text-secondary mb-1">Minimum Transaction Amount (₹)</label>
              <input
                id="minTransactionAmount"
                name="minTransactionAmount"
                type="number"
                min="0.01"
                step="0.01"
                value={form.minTransactionAmount}
                onChange={handleChange}
                className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
              />
            </div>
            <div>
              <label htmlFor="maxTransactionAmount" className="block text-sm font-medium text-text-secondary mb-1">Maximum Transaction Amount (₹)</label>
              <input
                id="maxTransactionAmount"
                name="maxTransactionAmount"
                type="number"
                min="0.01"
                step="0.01"
                value={form.maxTransactionAmount}
                onChange={handleChange}
                className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 md:grid-cols-3 gap-4 mt-4">
            {[
              { name: 'enableUpi', label: 'Enable UPI' },
              { name: 'enableCards', label: 'Enable Cards' },
              { name: 'enableNetbanking', label: 'Enable Net Banking' },
              { name: 'enableWallets', label: 'Enable Wallets' },
              { name: 'enableCod', label: 'Enable Cash on Delivery' },
            ].map(({ name, label }) => (
              <label key={name} className="flex items-center space-x-2 cursor-pointer">
                <input
                  type="checkbox"
                  name={name}
                  checked={form[name]}
                  onChange={handleChange}
                  className="w-4 h-4 text-primary-600 rounded"
                />
                <span className="text-sm text-text-primary">{label}</span>
              </label>
            ))}
          </div>
          <p className="text-xs text-text-secondary mt-3">
            Payment methods shown at checkout reflect your Razorpay account capabilities. These flags control which methods are offered to customers.
          </p>
        </div>

        {/* Actions */}
        <div className="flex items-center justify-between">
          <p className="text-xs text-text-secondary">
            {meta.updatedAt && `Last updated: ${new Date(meta.updatedAt).toLocaleString()}${meta.updatedBy ? ` by ${meta.updatedBy}` : ''}`}
          </p>
          <button type="submit" disabled={saving} className="btn-primary flex items-center disabled:opacity-50">
            {saving ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : <Save className="h-4 w-4 mr-2" />}
            {saving ? 'Saving...' : 'Save Configuration'}
          </button>
        </div>
      </form>

      {/* Audit History */}
      {auditHistory.length > 0 && (
        <div className="card p-6 mt-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4 flex items-center">
            <History className="h-5 w-5 mr-2" /> Configuration History
          </h2>
          <div className="space-y-2 max-h-64 overflow-y-auto">
            {auditHistory.map((entry, idx) => (
              <div key={idx} className="text-sm border-b border-secondary-100 dark:border-secondary-800 pb-2 last:border-0">
                <span className="font-medium text-text-primary">{entry.action}</span>
                <span className="text-text-secondary ml-2">by {entry.changedBy || 'system'}</span>
                <span className="text-text-secondary ml-2">{entry.createdAt ? new Date(entry.createdAt).toLocaleString() : ''}</span>
                {entry.changes && <p className="text-xs text-text-secondary mt-1">{entry.changes}</p>}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}

export default PaymentGatewaySettingsPage
