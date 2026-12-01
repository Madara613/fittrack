import React, { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import { 
  Flame, 
  Mail, 
  Lock, 
  User, 
  Eye, 
  EyeOff, 
  ArrowRight, 
  Loader2,
  Sparkles
} from 'lucide-react'
import { apiFetch } from '../api/config'
import { useWakeupNotice } from '../hooks/useWakeupNotice'
import Alert from '../components/Alert'
import ServerWakeupNotice from '../components/ServerWakeupNotice'

/**
 * Authentication page handling both Login and Signup with inline validation,
 * cold-start server wakeup notifications, and accessible touch targets.
 */
export default function AuthPage({ initialMode = 'login' }) {
  const [isLogin, setIsLogin] = useState(initialMode === 'login')
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: ''
  })
  const [fieldErrors, setFieldErrors] = useState({})
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState(null)
  const [successMessage, setSuccessMessage] = useState(null)

  const isServerWakingUp = useWakeupNotice(loading)
  const { login } = useAuth()
  const navigate = useNavigate()

  // Validate individual field or all fields
  const validateField = (fieldName, value) => {
    let error = null
    const trimmed = (value || '').trim()

    if (fieldName === 'name' && !isLogin) {
      if (!trimmed) {
        error = 'Full name is required.'
      } else if (trimmed.length < 2) {
        error = 'Name must be at least 2 characters.'
      }
    }

    if (fieldName === 'email') {
      if (!trimmed) {
        error = 'Email address is required.'
      } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
        error = 'Please enter a valid email address.'
      }
    }

    if (fieldName === 'password') {
      if (!value) {
        error = 'Password is required.'
      } else if (!isLogin && value.length < 6) {
        error = 'Password must be at least 6 characters long.'
      }
    }

    return error
  }

  const handleInputChange = (e) => {
    const { name, value } = e.target
    setFormData(prev => ({ ...prev, [name]: value }))

    // Clear inline error when typing
    if (fieldErrors[name]) {
      setFieldErrors(prev => {
        const next = { ...prev }
        delete next[name]
        return next
      })
    }
    if (errorMessage) setErrorMessage(null)
  }

  const handleBlur = (e) => {
    const { name, value } = e.target
    const error = validateField(name, value)
    if (error) {
      setFieldErrors(prev => ({ ...prev, [name]: error }))
    }
  }

  const switchMode = (mode) => {
    setIsLogin(mode)
    navigate(mode ? '/login' : '/signup', { replace: true })
    setFieldErrors({})
    setErrorMessage(null)
    setSuccessMessage(null)
  }

  const validateAll = () => {
    const errors = {}
    if (!isLogin) {
      const nameErr = validateField('name', formData.name)
      if (nameErr) errors.name = nameErr
    }

    const emailErr = validateField('email', formData.email)
    if (emailErr) errors.email = emailErr

    const passwordErr = validateField('password', formData.password)
    if (passwordErr) errors.password = passwordErr

    setFieldErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setErrorMessage(null)
    setSuccessMessage(null)

    if (!validateAll()) {
      return
    }

    setLoading(true)

    try {
      const endpoint = isLogin ? '/auth/login' : '/auth/signup'
      const payload = isLogin
        ? { email: formData.email.trim(), password: formData.password }
        : { name: formData.name.trim(), email: formData.email.trim(), password: formData.password }

      const response = await apiFetch(endpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      })

      const data = await response.json().catch(() => null)

      if (!response.ok) {
        let msg = 'Authentication failed. Please check your credentials.'
        if (data && data.message) {
          msg = data.message
        } else if (response.status === 401) {
          msg = 'Invalid email or password.'
        } else if (response.status === 400) {
          msg = data?.error || 'Bad request. Please review your input details.'
        } else if (response.status === 503) {
          msg = 'Database connection issue. The server may still be initializing, please retry.'
        }
        throw new Error(msg)
      }

      setSuccessMessage(isLogin ? 'Welcome back! Redirecting to dashboard...' : 'Account created! Redirecting...')

      // Short delay for visual confirmation before navigating
      setTimeout(() => {
        login(data)
        navigate('/dashboard', { replace: true })
      }, 500)
    } catch (err) {
      setErrorMessage(err.message || 'Something went wrong. Please check your internet connection.')
    } finally {
      setLoading(false)
    }
  }

  const fillDemoAccount = () => {
    setIsLogin(true)
    setFormData({
      name: '',
      email: 'test@test.com',
      password: 'test1234'
    })
    setFieldErrors({})
    setErrorMessage(null)
  }

  return (
    <div className="min-h-screen bg-[#0B0B0F] flex items-center justify-center p-4 sm:p-6 relative overflow-hidden selection:bg-[#FF4D4D] selection:text-white">
      {/* Dynamic Ambient Background Glows */}
      <div className="fixed inset-0 pointer-events-none overflow-hidden" aria-hidden="true">
        <div className="absolute top-1/4 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[520px] h-[520px] bg-gradient-to-tr from-[#FF4D4D]/15 to-[#FF7A45]/10 rounded-full blur-[140px]" />
        <div className="absolute -bottom-20 -right-20 w-[380px] h-[380px] bg-[#FF4D4D]/10 rounded-full blur-[120px]" />
        <div className="absolute -top-20 -left-20 w-[340px] h-[340px] bg-[#FF7A45]/10 rounded-full blur-[110px]" />
      </div>

      <div className="relative w-full max-w-md z-10 my-6 sm:my-8">
        {/* Brand Header */}
        <div className="text-center mb-6 sm:mb-8">
          <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-gradient-to-tr from-[#FF4D4D] to-[#FF7A45] p-0.5 shadow-xl shadow-[#FF4D4D]/25 mb-3.5 transform hover:scale-105 transition-transform duration-300">
            <div className="w-full h-full bg-[#1C1C22] rounded-[14px] flex items-center justify-center">
              <Flame className="w-7 h-7 text-[#FF4D4D] fill-[#FF4D4D]/20 animate-pulse" aria-hidden="true" />
            </div>
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-white">
            Fit<span className="gradient-text">Track</span>
          </h1>
          <p className="text-[#A1A1AA] text-sm mt-1.5 font-medium">
            Elevate your training & reach peak performance
          </p>
        </div>

        {/* Auth Centered Card Panel */}
        <div className="card-panel-glow p-6 sm:p-10 backdrop-blur-xl border border-white/[0.08]">
          {/* Segmented Mode Switcher */}
          <div className="flex rounded-xl bg-[#121217] p-1 mb-6 sm:mb-8 border border-white/[0.05]" role="tablist" aria-label="Authentication modes">
            <button
              type="button"
              role="tab"
              aria-selected={isLogin}
              onClick={() => switchMode(true)}
              className={`flex-1 min-h-[44px] py-2.5 px-3 text-xs sm:text-sm font-semibold rounded-lg transition-all duration-200 cursor-pointer flex items-center justify-center ${
                isLogin
                  ? 'bg-gradient-to-r from-[#FF4D4D] to-[#FF7A45] text-white shadow-md shadow-[#FF4D4D]/30'
                  : 'text-[#A1A1AA] hover:text-white'
              }`}
            >
              Log In
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={!isLogin}
              onClick={() => switchMode(false)}
              className={`flex-1 min-h-[44px] py-2.5 px-3 text-xs sm:text-sm font-semibold rounded-lg transition-all duration-200 cursor-pointer flex items-center justify-center ${
                !isLogin
                  ? 'bg-gradient-to-r from-[#FF4D4D] to-[#FF7A45] text-white shadow-md shadow-[#FF4D4D]/30'
                  : 'text-[#A1A1AA] hover:text-white'
              }`}
            >
              Sign Up
            </button>
          </div>

          {/* Form Header */}
          <div className="mb-6">
            <h2 className="text-xl sm:text-2xl font-bold text-white tracking-tight">
              {isLogin ? 'Welcome back' : 'Create an account'}
            </h2>
            <p className="text-xs sm:text-sm text-[#A1A1AA] mt-1">
              {isLogin
                ? 'Enter your credentials to access your dashboard'
                : 'Start tracking your workouts and fitness progress'}
            </p>
          </div>

          {/* Server Wakeup Warning */}
          <ServerWakeupNotice visible={isServerWakingUp} />

          {/* Dismissible Feedback Alerts */}
          <Alert
            type="error"
            message={errorMessage}
            onClose={() => setErrorMessage(null)}
          />
          <Alert
            type="success"
            message={successMessage}
            onClose={() => setSuccessMessage(null)}
          />

          {/* Auth Form */}
          <form onSubmit={handleSubmit} className="space-y-4 sm:space-y-5" noValidate>
            {!isLogin && (
              <div>
                <label
                  htmlFor="auth-name"
                  className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-2"
                >
                  Full Name <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                </label>
                <div className="relative">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                    <User className="w-4 h-4" aria-hidden="true" />
                  </div>
                  <input
                    id="auth-name"
                    type="text"
                    name="name"
                    value={formData.name}
                    onChange={handleInputChange}
                    onBlur={handleBlur}
                    placeholder="Alex Morgan"
                    required={!isLogin}
                    aria-invalid={Boolean(fieldErrors.name)}
                    aria-describedby={fieldErrors.name ? 'auth-name-error' : undefined}
                    className={`w-full min-h-[44px] pl-10 pr-4 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${
                      fieldErrors.name
                        ? 'border-red-500/80 focus:border-red-500 focus:ring-2 focus:ring-red-500/20'
                        : 'border-[#2A2A33] focus:border-[#FF4D4D] focus:ring-2 focus:ring-[#FF4D4D]/20'
                    }`}
                  />
                </div>
                {fieldErrors.name && (
                  <p id="auth-name-error" className="text-xs text-red-400 mt-1.5 font-medium">
                    {fieldErrors.name}
                  </p>
                )}
              </div>
            )}

            <div>
              <label
                htmlFor="auth-email"
                className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-2"
              >
                Email Address <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
              </label>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                  <Mail className="w-4 h-4" aria-hidden="true" />
                </div>
                <input
                  id="auth-email"
                  type="email"
                  name="email"
                  value={formData.email}
                  onChange={handleInputChange}
                  onBlur={handleBlur}
                  placeholder="athlete@example.com"
                  required
                  aria-invalid={Boolean(fieldErrors.email)}
                  aria-describedby={fieldErrors.email ? 'auth-email-error' : undefined}
                  className={`w-full min-h-[44px] pl-10 pr-4 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${
                    fieldErrors.email
                      ? 'border-red-500/80 focus:border-red-500 focus:ring-2 focus:ring-red-500/20'
                      : 'border-[#2A2A33] focus:border-[#FF4D4D] focus:ring-2 focus:ring-[#FF4D4D]/20'
                  }`}
                />
              </div>
              {fieldErrors.email && (
                <p id="auth-email-error" className="text-xs text-red-400 mt-1.5 font-medium">
                  {fieldErrors.email}
                </p>
              )}
            </div>

            <div>
              <div className="flex items-center justify-between mb-2">
                <label
                  htmlFor="auth-password"
                  className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider"
                >
                  Password <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                </label>
              </div>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                  <Lock className="w-4 h-4" aria-hidden="true" />
                </div>
                <input
                  id="auth-password"
                  type={showPassword ? 'text' : 'password'}
                  name="password"
                  value={formData.password}
                  onChange={handleInputChange}
                  onBlur={handleBlur}
                  placeholder={isLogin ? '••••••••' : 'Min 6 characters'}
                  required
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={fieldErrors.password ? 'auth-password-error' : undefined}
                  className={`w-full min-h-[44px] pl-10 pr-12 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${
                    fieldErrors.password
                      ? 'border-red-500/80 focus:border-red-500 focus:ring-2 focus:ring-red-500/20'
                      : 'border-[#2A2A33] focus:border-[#FF4D4D] focus:ring-2 focus:ring-[#FF4D4D]/20'
                  }`}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute inset-y-0 right-0 min-w-[44px] min-h-[44px] flex items-center justify-center text-[#A1A1AA] hover:text-white transition-colors cursor-pointer"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
              {fieldErrors.password && (
                <p id="auth-password-error" className="text-xs text-red-400 mt-1.5 font-medium">
                  {fieldErrors.password}
                </p>
              )}
            </div>

            {/* Gradient Primary Button with minimum 44px height */}
            <button
              type="submit"
              disabled={loading}
              className="w-full min-h-[46px] gradient-btn py-3 px-6 rounded-xl flex items-center justify-center gap-2 text-sm font-bold tracking-wide mt-2 cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed group"
            >
              {loading ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" />
                  <span>{isServerWakingUp ? 'Waking up server...' : 'Processing...'}</span>
                </>
              ) : (
                <>
                  <span>{isLogin ? 'Log In' : 'Sign Up'}</span>
                  <ArrowRight className="w-4 h-4 group-hover:translate-x-1 transition-transform" aria-hidden="true" />
                </>
              )}
            </button>
          </form>

          {/* Toggle Link Between Forms */}
          <div className="mt-6 sm:mt-7 pt-5 sm:pt-6 border-t border-white/[0.06] text-center text-xs sm:text-sm text-[#A1A1AA]">
            {isLogin ? (
              <p>
                Don't have an account?{' '}
                <button
                  type="button"
                  onClick={() => switchMode(false)}
                  className="text-white font-semibold hover:text-[#FF7A45] underline decoration-[#FF4D4D]/60 underline-offset-4 transition-colors cursor-pointer min-h-[44px] inline-flex items-center"
                >
                  Sign Up
                </button>
              </p>
            ) : (
              <p>
                Already have an account?{' '}
                <button
                  type="button"
                  onClick={() => switchMode(true)}
                  className="text-white font-semibold hover:text-[#FF7A45] underline decoration-[#FF4D4D]/60 underline-offset-4 transition-colors cursor-pointer min-h-[44px] inline-flex items-center"
                >
                  Log In
                </button>
              </p>
            )}
          </div>

          {/* Quick Demo Autofill Helper with 44px touch target */}
          <div className="mt-3 text-center">
            <button
              type="button"
              onClick={fillDemoAccount}
              className="min-h-[44px] inline-flex items-center justify-center gap-1.5 text-xs text-[#D1D5DB] hover:text-[#FF7A45] transition-colors py-2 px-3 rounded-lg hover:bg-white/[0.04] cursor-pointer"
            >
              <Sparkles className="w-3.5 h-3.5 text-[#FF7A45]" aria-hidden="true" />
              <span>Fill test demo account (test@test.com)</span>
            </button>
          </div>
        </div>

        {/* Footer info */}
        <p className="text-center text-xs text-[#A1A1AA] mt-6">
          FitTrack &bull; Powered by Spring Boot & React
        </p>
      </div>
    </div>
  )
}
