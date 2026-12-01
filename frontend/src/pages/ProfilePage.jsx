import React, { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import { apiFetch } from '../api/config'
import {
  Flame,
  Mail,
  Ruler,
  Scale,
  Target,
  Calendar,
  Save,
  ArrowLeft,
  LogOut,
  Loader2,
  Sparkles,
  TrendingUp,
  Activity
} from 'lucide-react'
import { useWakeupNotice } from '../hooks/useWakeupNotice'
import Alert from '../components/Alert'
import ServerWakeupNotice from '../components/ServerWakeupNotice'
import { ProfileSkeleton } from '../components/Skeleton'

/**
 * Profile page allowing athletes to configure personal fitness metrics
 * (height, weight, target goal weight, weekly workout frequency)
 * and view calculated health indicators like BMI and target delta.
 */
export default function ProfilePage() {
  const { user, token, logout } = useAuth()
  const navigate = useNavigate()

  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [errorMessage, setErrorMessage] = useState(null)
  const [successMessage, setSuccessMessage] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})

  const [profileData, setProfileData] = useState({
    name: user?.name || '',
    email: user?.email || '',
    height: '',
    weight: '',
    goalWeight: '',
    weeklyTarget: ''
  })

  const isServerWakingUp = useWakeupNotice(loading || saving)

  // Fetch current user profile on mount
  useEffect(() => {
    let ignore = false

    async function loadProfile() {
      if (!token) return
      try {
        const res = await apiFetch('/profile', {
          headers: {
            'Authorization': `Bearer ${token}`
          }
        })

        if (!res.ok) {
          if (res.status === 401) {
            logout()
            navigate('/login')
            return
          }
          throw new Error(`Failed to load profile (HTTP ${res.status})`)
        }

        const data = await res.json()
        if (!ignore) {
          setProfileData({
            name: data.name || user?.name || 'Athlete',
            email: data.email || user?.email || '',
            height: data.height != null ? data.height : '',
            weight: data.weight != null ? data.weight : '',
            goalWeight: data.goalWeight != null ? data.goalWeight : '',
            weeklyTarget: data.weeklyTarget != null ? data.weeklyTarget : ''
          })
        }
      } catch (err) {
        if (!ignore) {
          setErrorMessage(err.message || 'Error loading profile. Please try again.')
        }
      } finally {
        if (!ignore) {
          setLoading(false)
        }
      }
    }

    loadProfile()

    return () => {
      ignore = true
    }
  }, [token, logout, navigate, user])

  // Validate individual field
  const validateField = (name, value) => {
    if (value === '' || value === null || value === undefined) {
      return null // Fields are optional in profile, but validated when entered
    }

    const num = Number(value)
    if (isNaN(num)) {
      return 'Must be a valid number.'
    }

    if (name === 'height') {
      if (num < 50 || num > 260) {
        return 'Height must be between 50 cm and 260 cm.'
      }
    }

    if (name === 'weight') {
      if (num < 20 || num > 300) {
        return 'Weight must be between 20 kg and 300 kg.'
      }
    }

    if (name === 'goalWeight') {
      if (num < 20 || num > 300) {
        return 'Goal weight must be between 20 kg and 300 kg.'
      }
    }

    if (name === 'weeklyTarget') {
      if (!Number.isInteger(num) || num < 1 || num > 14) {
        return 'Weekly target must be a whole number between 1 and 14.'
      }
    }

    return null
  }

  const handleInputChange = (e) => {
    const { name, value } = e.target
    setProfileData(prev => ({ ...prev, [name]: value }))

    // Clear error on change
    if (fieldErrors[name]) {
      setFieldErrors(prev => {
        const next = { ...prev }
        delete next[name]
        return next
      })
    }
    if (successMessage) setSuccessMessage(null)
    if (errorMessage) setErrorMessage(null)
  }

  const handleBlur = (e) => {
    const { name, value } = e.target
    const err = validateField(name, value)
    if (err) {
      setFieldErrors(prev => ({ ...prev, [name]: err }))
    }
  }

  const validateAll = () => {
    const errors = {}
    const fields = ['height', 'weight', 'goalWeight', 'weeklyTarget']
    for (const f of fields) {
      const err = validateField(f, profileData[f])
      if (err) errors[f] = err
    }
    setFieldErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSave = async (e) => {
    e.preventDefault()
    setErrorMessage(null)
    setSuccessMessage(null)

    if (!validateAll()) {
      return
    }

    setSaving(true)

    try {
      const payload = {
        height: profileData.height !== '' ? parseFloat(profileData.height) : null,
        weight: profileData.weight !== '' ? parseFloat(profileData.weight) : null,
        goalWeight: profileData.goalWeight !== '' ? parseFloat(profileData.goalWeight) : null,
        weeklyTarget: profileData.weeklyTarget !== '' ? parseInt(profileData.weeklyTarget, 10) : null
      }

      const res = await apiFetch('/profile', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(payload)
      })

      if (!res.ok) {
        if (res.status === 401) {
          logout()
          navigate('/login')
          return
        }
        const errorData = await res.json().catch(() => null)
        throw new Error(errorData?.message || `Failed to update profile (HTTP ${res.status})`)
      }

      const updated = await res.json()
      setProfileData(prev => ({
        ...prev,
        height: updated.height != null ? updated.height : '',
        weight: updated.weight != null ? updated.weight : '',
        goalWeight: updated.goalWeight != null ? updated.goalWeight : '',
        weeklyTarget: updated.weeklyTarget != null ? updated.weeklyTarget : ''
      }))

      setSuccessMessage('Profile updated successfully!')
      setTimeout(() => setSuccessMessage(null), 4000)
    } catch (err) {
      setErrorMessage(err.message || 'Error saving profile. Please try again.')
    } finally {
      setSaving(false)
    }
  }

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  // Calculated Insights
  const heightM = profileData.height ? parseFloat(profileData.height) / 100 : null
  const weightKg = profileData.weight ? parseFloat(profileData.weight) : null
  const goalKg = profileData.goalWeight ? parseFloat(profileData.goalWeight) : null

  let bmi = null
  let bmiCategory = null
  if (heightM && weightKg && heightM > 0) {
    bmi = (weightKg / (heightM * heightM)).toFixed(1)
    if (bmi < 18.5) bmiCategory = { label: 'Underweight', color: 'text-amber-400 bg-amber-400/10' }
    else if (bmi < 25) bmiCategory = { label: 'Healthy Weight', color: 'text-emerald-400 bg-emerald-400/10' }
    else if (bmi < 30) bmiCategory = { label: 'Overweight', color: 'text-amber-400 bg-amber-400/10' }
    else bmiCategory = { label: 'Obese', color: 'text-rose-400 bg-rose-400/10' }
  }

  const weightDiff = (weightKg && goalKg) ? (goalKg - weightKg).toFixed(1) : null

  return (
    <div className="min-h-screen bg-[#0B0B0F] text-slate-100 selection:bg-[#FF4D4D] selection:text-white pb-16">
      {/* Background Ambient Glows */}
      <div className="fixed inset-0 pointer-events-none overflow-hidden" aria-hidden="true">
        <div className="absolute top-0 right-1/4 w-[600px] h-[600px] bg-[#FF4D4D]/10 rounded-full blur-[160px]" />
        <div className="absolute top-1/2 left-0 w-[500px] h-[500px] bg-[#FF7A45]/8 rounded-full blur-[140px]" />
      </div>

      <div className="relative max-w-4xl mx-auto px-4 sm:px-6 z-10">
        {/* Navigation Bar */}
        <header className="flex flex-wrap items-center justify-between gap-4 py-5 sm:py-6 border-b border-white/[0.06] mb-6 sm:mb-10">
          <div className="flex items-center gap-3">
            <Link to="/dashboard" className="flex items-center gap-3 group focus-visible:ring-2 focus-visible:ring-[#FF4D4D] rounded-xl">
              <div className="w-11 h-11 rounded-2xl bg-gradient-to-tr from-[#FF4D4D] to-[#FF7A45] p-0.5 shadow-lg shadow-[#FF4D4D]/25 group-hover:scale-105 transition-transform shrink-0">
                <div className="w-full h-full bg-[#1C1C22] rounded-[14px] flex items-center justify-center">
                  <Flame className="w-5 h-5 text-[#FF4D4D] fill-[#FF4D4D]/20" aria-hidden="true" />
                </div>
              </div>
              <div>
                <span className="text-xl font-extrabold tracking-tight text-white">
                  Fit<span className="gradient-text">Track</span>
                </span>
                <span className="hidden sm:inline-block ml-2 text-[10px] font-semibold uppercase tracking-wider px-2 py-0.5 rounded-full bg-white/[0.05] text-[#A1A1AA] border border-white/[0.08]">
                  Athlete Profile
                </span>
              </div>
            </Link>
          </div>

          <div className="flex items-center gap-2 sm:gap-3">
            <Link
              to="/dashboard"
              className="min-h-[44px] flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs sm:text-sm font-semibold text-[#A1A1AA] hover:text-white bg-[#1C1C22] hover:bg-[#25252D] border border-white/[0.08] transition-all cursor-pointer focus-visible:ring-2 focus-visible:ring-[#FF4D4D]"
            >
              <ArrowLeft className="w-4 h-4" aria-hidden="true" />
              <span>Back to Dashboard</span>
            </Link>

            <button
              type="button"
              onClick={handleLogout}
              className="min-h-[44px] flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs sm:text-sm font-semibold text-[#A1A1AA] hover:text-white bg-[#1C1C22] hover:bg-[#25252D] border border-white/[0.08] transition-all cursor-pointer focus-visible:ring-2 focus-visible:ring-[#FF4D4D]"
            >
              <LogOut className="w-4 h-4" aria-hidden="true" />
              <span>Log Out</span>
            </button>
          </div>
        </header>

        {/* Global Feedback Notifications */}
        <ServerWakeupNotice visible={isServerWakingUp} />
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

        {/* User Identity Header Card */}
        <div className="card-panel-glow p-6 sm:p-9 mb-8 relative overflow-hidden">
          <div className="flex flex-col sm:flex-row sm:items-center gap-4 sm:gap-6">
            <div className="w-16 h-16 sm:w-20 sm:h-20 rounded-2xl bg-gradient-to-tr from-[#FF4D4D] to-[#FF7A45] p-1 shadow-xl shadow-[#FF4D4D]/25 shrink-0">
              <div className="w-full h-full bg-[#1C1C22] rounded-[14px] flex items-center justify-center font-extrabold text-2xl text-transparent bg-clip-text bg-gradient-to-r from-[#FF4D4D] to-[#FF7A45]">
                {profileData.name ? profileData.name.charAt(0).toUpperCase() : 'U'}
              </div>
            </div>

            <div className="flex-1 min-w-0">
              <div className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-[#FF4D4D]/10 border border-[#FF4D4D]/25 text-[#FF4D4D] text-[11px] font-bold mb-1.5 sm:mb-2">
                <Sparkles className="w-3 h-3" aria-hidden="true" />
                <span>Verified Athlete</span>
              </div>
              <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight truncate">
                {profileData.name || 'Athlete'}
              </h1>
              <p className="text-[#A1A1AA] text-sm flex items-center gap-2 mt-1 truncate">
                <Mail className="w-4 h-4 text-[#A1A1AA] shrink-0" aria-hidden="true" />
                <span className="truncate">{profileData.email || 'user@example.com'}</span>
              </p>
            </div>
          </div>
        </div>

        {/* Main Content Layout */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 sm:gap-8">
          {/* Editable Form (2 Cols on lg) */}
          <div className="lg:col-span-2">
            <div className="card-panel p-6 sm:p-8 border border-white/[0.08]">
              <div className="mb-6">
                <h2 className="text-lg sm:text-xl font-bold text-white tracking-tight">Fitness Metrics & Goals</h2>
                <p className="text-xs sm:text-sm text-[#A1A1AA] mt-1 leading-relaxed">
                  Keep your physical measurements and targets up to date for accurate fitness calculations.
                </p>
              </div>

              {loading ? (
                <ProfileSkeleton />
              ) : (
                <form onSubmit={handleSave} className="space-y-5" noValidate>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 sm:gap-5">
                    {/* Height */}
                    <div>
                      <label
                        htmlFor="profile-height"
                        className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-2"
                      >
                        Height (cm)
                      </label>
                      <div className="relative">
                        <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                          <Ruler className="w-4 h-4" aria-hidden="true" />
                        </div>
                        <input
                          id="profile-height"
                          type="number"
                          step="0.5"
                          min="50"
                          max="260"
                          name="height"
                          value={profileData.height}
                          onChange={handleInputChange}
                          onBlur={handleBlur}
                          placeholder="e.g. 178"
                          aria-invalid={Boolean(fieldErrors.height)}
                          aria-describedby={fieldErrors.height ? 'profile-height-error' : undefined}
                          className={`w-full min-h-[44px] pl-10 pr-4 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${fieldErrors.height
                              ? 'border-red-500 focus:border-red-500'
                              : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                            }`}
                        />
                      </div>
                      {fieldErrors.height ? (
                        <p id="profile-height-error" className="text-xs text-red-400 mt-1.5 font-medium">
                          {fieldErrors.height}
                        </p>
                      ) : (
                        <span className="text-[11px] text-[#A1A1AA] mt-1 block">Sensible range: 50 – 260 cm</span>
                      )}
                    </div>

                    {/* Current Weight */}
                    <div>
                      <label
                        htmlFor="profile-weight"
                        className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-2"
                      >
                        Current Weight (kg)
                      </label>
                      <div className="relative">
                        <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                          <Scale className="w-4 h-4" aria-hidden="true" />
                        </div>
                        <input
                          id="profile-weight"
                          type="number"
                          step="0.1"
                          min="20"
                          max="300"
                          name="weight"
                          value={profileData.weight}
                          onChange={handleInputChange}
                          onBlur={handleBlur}
                          placeholder="e.g. 75.5"
                          aria-invalid={Boolean(fieldErrors.weight)}
                          aria-describedby={fieldErrors.weight ? 'profile-weight-error' : undefined}
                          className={`w-full min-h-[44px] pl-10 pr-4 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${fieldErrors.weight
                              ? 'border-red-500 focus:border-red-500'
                              : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                            }`}
                        />
                      </div>
                      {fieldErrors.weight ? (
                        <p id="profile-weight-error" className="text-xs text-red-400 mt-1.5 font-medium">
                          {fieldErrors.weight}
                        </p>
                      ) : (
                        <span className="text-[11px] text-[#A1A1AA] mt-1 block">Sensible range: 20 – 300 kg</span>
                      )}
                    </div>

                    {/* Goal Weight */}
                    <div>
                      <label
                        htmlFor="profile-goal-weight"
                        className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-2"
                      >
                        Goal Weight (kg)
                      </label>
                      <div className="relative">
                        <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                          <Target className="w-4 h-4" aria-hidden="true" />
                        </div>
                        <input
                          id="profile-goal-weight"
                          type="number"
                          step="0.1"
                          min="20"
                          max="300"
                          name="goalWeight"
                          value={profileData.goalWeight}
                          onChange={handleInputChange}
                          onBlur={handleBlur}
                          placeholder="e.g. 70.0"
                          aria-invalid={Boolean(fieldErrors.goalWeight)}
                          aria-describedby={fieldErrors.goalWeight ? 'profile-goal-weight-error' : undefined}
                          className={`w-full min-h-[44px] pl-10 pr-4 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${fieldErrors.goalWeight
                              ? 'border-red-500 focus:border-red-500'
                              : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                            }`}
                        />
                      </div>
                      {fieldErrors.goalWeight ? (
                        <p id="profile-goal-weight-error" className="text-xs text-red-400 mt-1.5 font-medium">
                          {fieldErrors.goalWeight}
                        </p>
                      ) : (
                        <span className="text-[11px] text-[#A1A1AA] mt-1 block">Target body mass</span>
                      )}
                    </div>

                    {/* Weekly Target */}
                    <div>
                      <label
                        htmlFor="profile-weekly-target"
                        className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-2"
                      >
                        Weekly Target (Sessions)
                      </label>
                      <div className="relative">
                        <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#A1A1AA]">
                          <Calendar className="w-4 h-4" aria-hidden="true" />
                        </div>
                        <input
                          id="profile-weekly-target"
                          type="number"
                          step="1"
                          min="1"
                          max="14"
                          name="weeklyTarget"
                          value={profileData.weeklyTarget}
                          onChange={handleInputChange}
                          onBlur={handleBlur}
                          placeholder="e.g. 4"
                          aria-invalid={Boolean(fieldErrors.weeklyTarget)}
                          aria-describedby={fieldErrors.weeklyTarget ? 'profile-weekly-target-error' : undefined}
                          className={`w-full min-h-[44px] pl-10 pr-4 py-3 bg-[#121217] border rounded-xl text-white placeholder-[#A1A1AA]/60 text-sm focus:outline-none transition-all duration-200 ${fieldErrors.weeklyTarget
                              ? 'border-red-500 focus:border-red-500'
                              : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                            }`}
                        />
                      </div>
                      {fieldErrors.weeklyTarget ? (
                        <p id="profile-weekly-target-error" className="text-xs text-red-400 mt-1.5 font-medium">
                          {fieldErrors.weeklyTarget}
                        </p>
                      ) : (
                        <span className="text-[11px] text-[#A1A1AA] mt-1 block">Planned sessions (1 – 14)</span>
                      )}
                    </div>
                  </div>

                  <div className="pt-4 border-t border-white/[0.06] flex items-center justify-end">
                    <button
                      type="submit"
                      disabled={saving}
                      className="gradient-btn min-h-[44px] py-3 px-6 rounded-xl flex items-center justify-center gap-2 text-sm font-bold tracking-wide cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed group w-full sm:w-auto focus-visible:ring-2 focus-visible:ring-[#FF4D4D]"
                    >
                      {saving ? (
                        <>
                          <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" />
                          <span>{isServerWakingUp ? 'Waking up server...' : 'Saving Changes...'}</span>
                        </>
                      ) : (
                        <>
                          <Save className="w-4 h-4" aria-hidden="true" />
                          <span>Save Profile</span>
                        </>
                      )}
                    </button>
                  </div>
                </form>
              )}
            </div>
          </div>

          {/* Fitness Insights & Calculations Sidebar */}
          <div className="space-y-4 sm:space-y-5">
            {/* BMI Card */}
            <div className="card-panel p-5 sm:p-6 border border-white/[0.08]">
              <div className="flex items-center justify-between mb-3">
                <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Body Mass Index</span>
                <Activity className="w-4 h-4 text-[#FF4D4D]" aria-hidden="true" />
              </div>

              {bmi ? (
                <div>
                  <div className="flex items-baseline gap-2">
                    <div className="text-3xl font-extrabold text-white">{bmi}</div>
                    <span className="text-xs text-[#A1A1AA]">kg/m²</span>
                  </div>
                  {bmiCategory && (
                    <div className="mt-2">
                      <span className={`inline-block px-2.5 py-0.5 rounded-full text-xs font-semibold ${bmiCategory.color}`}>
                        {bmiCategory.label}
                      </span>
                    </div>
                  )}
                </div>
              ) : (
                <div className="text-xs text-[#A1A1AA] italic py-2">
                  Enter both height and weight to calculate your BMI automatically.
                </div>
              )}
            </div>

            {/* Goal Weight Delta */}
            <div className="card-panel p-5 sm:p-6 border border-white/[0.08]">
              <div className="flex items-center justify-between mb-3">
                <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Target Delta</span>
                <TrendingUp className="w-4 h-4 text-[#FF7A45]" aria-hidden="true" />
              </div>

              {weightDiff !== null ? (
                <div>
                  <div className="text-2xl font-extrabold text-white">
                    {Number(weightDiff) > 0 ? `+${weightDiff}` : weightDiff} <span className="text-xs font-normal text-[#A1A1AA]">kg</span>
                  </div>
                  <p className="text-xs text-[#A1A1AA] mt-1.5 leading-relaxed">
                    {Number(weightDiff) === 0
                      ? 'You have reached your target weight goal!'
                      : Number(weightDiff) < 0
                        ? `${Math.abs(Number(weightDiff))} kg to reduce to reach target.`
                        : `${weightDiff} kg to gain to reach target.`}
                  </p>
                </div>
              ) : (
                <div className="text-xs text-[#A1A1AA] italic py-2">
                  Enter current weight and goal weight to see your progress delta.
                </div>
              )}
            </div>

            {/* Weekly Target Badge */}
            <div className="card-panel p-5 sm:p-6 border border-white/[0.08]">
              <div className="flex items-center justify-between mb-3">
                <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Weekly Commitment</span>
                <Calendar className="w-4 h-4 text-[#FF4D4D]" aria-hidden="true" />
              </div>

              <div className="text-2xl font-extrabold text-white">
                {profileData.weeklyTarget ? `${profileData.weeklyTarget} Sessions` : '--'}
              </div>
              <p className="text-xs text-[#A1A1AA] mt-1">
                Planned workouts per week
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
