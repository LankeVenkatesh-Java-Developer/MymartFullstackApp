import { useState, useEffect } from 'react'
import { emailService } from '../../services/api/emailService'
import { unwrap } from '../../utils/apiMappers'
import {
  Mail, Save, Loader2, CheckCircle2, XCircle, Send, Wifi,
  Eye, EyeOff, AlertTriangle
} from 'lucide-react'
import { toast } from 'react-toastify'

const EMPTY_FORM = {
  smtpHost: '',
  smtpPort: 587,
  smtpUsername: '',
  smtpPassword: '',
  senderEmail: '',
  senderName: 'MyMart',
  authEnabled: true,
  starttlsEnabled: true,
  sslEnabled: false,
  enabled: true,
}

const EmailSettingsPage = () => {
  const [form, setForm] = useState(EMPTY_FORM)
  const [meta, setMeta] = useState({ configured: false, passwordSet: false, updatedAt: null, updatedBy: null })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [testing, setTesting] = useState(false)
  const [sendingTest, setSendingTest] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const [connectionStatus, setConnectionStatus] = useState(null) // { success, message }

  const loadSettings = async () => {
    setLoading(true)
    try {
      const res = await emailService.getSettings()
      const data = unwrap(res) || {}
      setForm({
        smtpHost: data.smtpHost || '',
        smtpPort: data.smtpPort || 587,
        smtpUsername: data.smtpUsername || '',
        smtpPassword: '',
        senderEmail: data.senderEmail || '',
        senderName: data.senderName || 'MyMart',
        authEnabled: data.authEnabled ?? true,
        starttlsEnabled: data.starttlsEnabled ?? true,
        sslEnabled: data.sslEnabled ?? false,
        enabled: data.enabled ?? true,
      })
      setMeta({
        configured: !!data.configured,
        passwordSet: !!data.passwordSet,
        updatedAt: data.updatedAt,
        updatedBy: data.updatedBy,
      })
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load email settings')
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
    if (!form.smtpHost.trim()) return 'SMTP Host is required'
    if (!form.smtpPort || form.smtpPort < 1 || form.smtpPort > 65535) return 'SMTP Port must be between 1 and 65535'
    if (!form.smtpUsername.trim()) return 'SMTP Username is required'
    if (!form.senderEmail.trim()) return 'Sender Email is required'
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.senderEmail)) return 'Sender Email must be a valid email address'
    if (!form.senderName.trim()) return 'Sender Display Name is required'
    if (!meta.passwordSet && !form.smtpPassword) return 'SMTP Password is required for initial configuration'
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
      const payload = { ...form, smtpPort: Number(form.smtpPort) }
      if (!payload.smtpPassword) delete payload.smtpPassword
      const res = await emailService.saveSettings(payload)
      const data = unwrap(res)
      setMeta(prev => ({ ...prev, configured: true, passwordSet: data?.passwordSet ?? true, updatedAt: data?.updatedAt, updatedBy: data?.updatedBy }))
      setForm(prev => ({ ...prev, smtpPassword: '' }))
      toast.success('Email settings saved successfully')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to save email settings')
    } finally {
      setSaving(false)
    }
  }

  const handleTestConnection = async () => {
    setTesting(true)
    setConnectionStatus(null)
    try {
      const res = await emailService.testConnection()
      const result = unwrap(res)
      setConnectionStatus(result)
      if (result?.success) {
        toast.success(result.message || 'SMTP connection successful')
      } else {
        toast.error(result?.message || 'Connection failed')
      }
    } catch (err) {
      const message = err.apiMessage || 'Connection test failed'
      setConnectionStatus({ success: false, message })
      toast.error(message)
    } finally {
      setTesting(false)
    }
  }

  const handleSendTestEmail = async () => {
    const to = window.prompt('Enter recipient email for the test message:', form.senderEmail || '')
    if (!to) return
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(to)) {
      toast.error('Please enter a valid email address')
      return
    }
    setSendingTest(true)
    try {
      const res = await emailService.sendTestEmail(to)
      const result = unwrap(res)
      if (result?.success) {
        toast.success(result.message || `Test email sent to ${to}`)
      } else {
        toast.error(result?.message || 'Failed to send test email')
      }
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to send test email')
    } finally {
      setSendingTest(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="h-10 w-10 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-8">
        <div>
          <h1 className="text-2xl font-bold text-text-primary flex items-center">
            <Mail className="h-7 w-7 mr-3 text-primary-600 dark:text-primary-400" />
            Email Configuration
          </h1>
          <p className="text-text-secondary mt-1">Configure SMTP settings for transactional emails</p>
        </div>
        <div className="flex items-center space-x-3">
          {meta.configured ? (
            <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-accent-100 text-accent-800 dark:bg-accent-900/30 dark:text-accent-300">
              <CheckCircle2 className="h-4 w-4 mr-1" /> Configured
            </span>
          ) : (
            <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-secondary-100 text-secondary-700 dark:bg-secondary-800 dark:text-secondary-300">
              <AlertTriangle className="h-4 w-4 mr-1" /> Using environment defaults
            </span>
          )}
          {form.enabled ? (
            <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-accent-100 text-accent-800 dark:bg-accent-900/30 dark:text-accent-300">
              Enabled
            </span>
          ) : (
            <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-error/10 text-error">
              Disabled
            </span>
          )}
        </div>
      </div>

      <form onSubmit={handleSave} className="space-y-6">
        {/* SMTP Server */}
        <div className="card p-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4">SMTP Server</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">SMTP Host *</label>
              <input
                type="text"
                name="smtpHost"
                value={form.smtpHost}
                onChange={handleChange}
                placeholder="smtp.gmail.com"
                className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                required
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">SMTP Port *</label>
              <input
                type="number"
                name="smtpPort"
                value={form.smtpPort}
                onChange={handleChange}
                placeholder="587"
                min="1"
                max="65535"
                className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                required
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">SMTP Username *</label>
              <input
                type="text"
                name="smtpUsername"
                value={form.smtpUsername}
                onChange={handleChange}
                placeholder="your-email@gmail.com"
                autoComplete="off"
                className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                required
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">
                SMTP Password {meta.passwordSet ? '(leave blank to keep current)' : '*'}
              </label>
              <div className="relative">
                <input
                  type={showPassword ? 'text' : 'password'}
                  name="smtpPassword"
                  value={form.smtpPassword}
                  onChange={handleChange}
                  placeholder={meta.passwordSet ? '••••••••••••' : 'App password'}
                  autoComplete="new-password"
                  className="w-full px-4 py-2 pr-10 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-text-secondary hover:text-text-primary"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              {meta.passwordSet && (
                <p className="text-xs text-text-secondary mt-1">Password is stored encrypted and never displayed.</p>
              )}
            </div>
          </div>
        </div>

        {/* Sender */}
        <div className="card p-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4">Sender Identity</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">Sender Email *</label>
              <input
                type="email"
                name="senderEmail"
                value={form.senderEmail}
                onChange={handleChange}
                placeholder="noreply@mymart.com"
                className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                required
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-secondary mb-1">Sender Display Name *</label>
              <input
                type="text"
                name="senderName"
                value={form.senderName}
                onChange={handleChange}
                placeholder="MyMart"
                className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                required
              />
            </div>
          </div>
        </div>

        {/* Protocol & toggles */}
        <div className="card p-6">
          <h2 className="text-lg font-semibold text-text-primary mb-4">Protocol & Notifications</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <label className="flex items-center space-x-3 p-3 border border-secondary-200 dark:border-secondary-700 rounded-lg cursor-pointer hover:bg-secondary-50 dark:hover:bg-secondary-800">
              <input type="checkbox" name="authEnabled" checked={form.authEnabled} onChange={handleChange} className="h-4 w-4 text-primary-600 rounded" />
              <span className="text-sm text-text-primary">SMTP Authentication</span>
            </label>
            <label className="flex items-center space-x-3 p-3 border border-secondary-200 dark:border-secondary-700 rounded-lg cursor-pointer hover:bg-secondary-50 dark:hover:bg-secondary-800">
              <input type="checkbox" name="starttlsEnabled" checked={form.starttlsEnabled} onChange={handleChange} className="h-4 w-4 text-primary-600 rounded" />
              <span className="text-sm text-text-primary">TLS / STARTTLS</span>
            </label>
            <label className="flex items-center space-x-3 p-3 border border-secondary-200 dark:border-secondary-700 rounded-lg cursor-pointer hover:bg-secondary-50 dark:hover:bg-secondary-800">
              <input type="checkbox" name="sslEnabled" checked={form.sslEnabled} onChange={handleChange} className="h-4 w-4 text-primary-600 rounded" />
              <span className="text-sm text-text-primary">SSL</span>
            </label>
            <label className="flex items-center space-x-3 p-3 border border-secondary-200 dark:border-secondary-700 rounded-lg cursor-pointer hover:bg-secondary-50 dark:hover:bg-secondary-800">
              <input type="checkbox" name="enabled" checked={form.enabled} onChange={handleChange} className="h-4 w-4 text-primary-600 rounded" />
              <span className="text-sm text-text-primary">Enable Notifications</span>
            </label>
          </div>
          <p className="text-xs text-text-secondary mt-3">
            For Gmail: use port 587 with STARTTLS enabled, or port 465 with SSL enabled. Use a Gmail App Password, not your account password.
          </p>
        </div>

        {/* Actions */}
        <div className="card p-6">
          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
            <div className="flex items-center space-x-3">
              <button
                type="button"
                onClick={handleTestConnection}
                disabled={testing}
                className="btn-outline flex items-center"
              >
                {testing ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : <Wifi className="h-4 w-4 mr-2" />}
                Test Connection
              </button>
              <button
                type="button"
                onClick={handleSendTestEmail}
                disabled={sendingTest}
                className="btn-outline flex items-center"
              >
                {sendingTest ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : <Send className="h-4 w-4 mr-2" />}
                Send Test Email
              </button>
            </div>
            <button type="submit" disabled={saving} className="btn-primary flex items-center justify-center">
              {saving ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : <Save className="h-4 w-4 mr-2" />}
              Save Settings
            </button>
          </div>

          {connectionStatus && (
            <div className={`mt-4 p-3 rounded-lg flex items-start ${connectionStatus.success ? 'bg-accent-50 dark:bg-accent-900/20 border border-accent-200 dark:border-accent-800' : 'bg-error/10 border border-error/30'}`}>
              {connectionStatus.success
                ? <CheckCircle2 className="h-5 w-5 text-accent-600 dark:text-accent-400 mr-2 flex-shrink-0 mt-0.5" />
                : <XCircle className="h-5 w-5 text-error mr-2 flex-shrink-0 mt-0.5" />}
              <div>
                <p className={`text-sm font-medium ${connectionStatus.success ? 'text-accent-800 dark:text-accent-300' : 'text-error'}`}>
                  {connectionStatus.success ? 'Connection Successful' : 'Connection Failed'}
                </p>
                <p className="text-sm text-text-secondary">{connectionStatus.message}</p>
                {connectionStatus.durationMs != null && (
                  <p className="text-xs text-text-secondary mt-1">Response time: {connectionStatus.durationMs}ms</p>
                )}
              </div>
            </div>
          )}

          {meta.updatedAt && (
            <p className="text-xs text-text-secondary mt-4">
              Last updated: {new Date(meta.updatedAt).toLocaleString()}{meta.updatedBy ? ` by ${meta.updatedBy}` : ''}
            </p>
          )}
        </div>
      </form>
    </div>
  )
}

export default EmailSettingsPage
