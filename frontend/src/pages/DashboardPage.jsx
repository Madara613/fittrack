import React, { useState, useEffect } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import { 
  Flame, 
  Dumbbell, 
  Calendar, 
  Clock, 
  LogOut, 
  Plus, 
  CheckCircle2, 
  ShieldCheck, 
  Trash2,
  Sparkles,
  Loader2,
  X
} from 'lucide-react'
import { apiFetch } from '../api/config'
import { useWakeupNotice } from '../hooks/useWakeupNotice'
import Alert from '../components/Alert'
import ServerWakeupNotice from '../components/ServerWakeupNotice'
import EmptyState from '../components/EmptyState'
import { StatCardSkeleton, WorkoutCardSkeleton } from '../components/Skeleton'
import WeightProgressChart from '../components/WeightProgressChart'
import WeeklyProgressBar from '../components/WeeklyProgressBar'

/**
 * Main dashboard displaying user workouts, fitness metrics,
 * and a modal dialog to log new workout sessions.
 */
export default function DashboardPage() {
  const { user, token, logout } = useAuth()
  const navigate = useNavigate()

  const [workouts, setWorkouts] = useState([])
  const [progressLogs, setProgressLogs] = useState([])
  const [profile, setProfile] = useState(null)
  const [loadingWorkouts, setLoadingWorkouts] = useState(true)
  const [workoutError, setWorkoutError] = useState(null)
  const [successMessage, setSuccessMessage] = useState(null)
  const [showAddModal, setShowAddModal] = useState(false)
  const [submittingWorkout, setSubmittingWorkout] = useState(false)
  const [savingProgress, setSavingProgress] = useState(false)
  const [modalErrors, setModalErrors] = useState({})

  const [newWorkout, setNewWorkout] = useState({
    type: 'Chest & Triceps',
    sets: 4,
    reps: 10,
    durationMinutes: 45,
    calories: 320
  })

  const isServerWakingUp = useWakeupNotice(loadingWorkouts || submittingWorkout || savingProgress)

  // Fetch workouts, weight progress logs, and user profile on mount
  useEffect(() => {
    let ignore = false

    async function initialLoad() {
      if (!token) return
      setLoadingWorkouts(true)
      try {
        const [workoutsRes, progressRes, profileRes] = await Promise.all([
          apiFetch('/workouts', { headers: { 'Authorization': `Bearer ${token}` } }),
          apiFetch('/progress', { headers: { 'Authorization': `Bearer ${token}` } }),
          apiFetch('/profile', { headers: { 'Authorization': `Bearer ${token}` } })
        ])

        if (!workoutsRes.ok) {
          if (workoutsRes.status === 401) {
            logout()
            navigate('/login')
            return
          }
          throw new Error(`Failed to load workouts (HTTP ${workoutsRes.status})`)
        }

        const workoutsData = await workoutsRes.json()
        const progressData = progressRes.ok ? await progressRes.json() : []
        const profileData = profileRes.ok ? await profileRes.json() : null

        if (!ignore) {
          setWorkouts(Array.isArray(workoutsData) ? workoutsData : [])
          setProgressLogs(Array.isArray(progressData) ? progressData : [])
          if (profileData) setProfile(profileData)
        }
      } catch (err) {
        if (!ignore) {
          setWorkoutError(err.message || 'Error loading dashboard data. Please try again.')
        }
      } finally {
        if (!ignore) {
          setLoadingWorkouts(false)
        }
      }
    }

    initialLoad()

    return () => {
      ignore = true
    }
  }, [token, logout, navigate])

  const handleAddProgressLog = async ({ weight, date }) => {
    setSavingProgress(true)
    try {
      const res = await apiFetch('/progress', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({ weight, date })
      })

      if (!res.ok) {
        const errData = await res.json().catch(() => null)
        throw new Error(errData?.message || 'Failed to record weight check-in.')
      }

      const created = await res.json()
      setProgressLogs(prev => {
        const next = [...prev, created]
        return next.sort((a, b) => (a.date > b.date ? 1 : a.date < b.date ? -1 : 0))
      })
      setSuccessMessage(`Logged ${created.weight} kg check-in successfully!`)
      setTimeout(() => setSuccessMessage(null), 4000)
    } finally {
      setSavingProgress(false)
    }
  }

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  // Validate modal workout inputs
  const validateWorkoutForm = () => {
    const errors = {}
    const trimmedType = (newWorkout.type || '').trim()

    if (!trimmedType) {
      errors.type = 'Workout type is required.'
    } else if (trimmedType.length > 50) {
      errors.type = 'Workout type must be 50 characters or less.'
    }

    const setsNum = Number(newWorkout.sets)
    if (newWorkout.sets === '' || isNaN(setsNum) || setsNum < 1 || setsNum > 50) {
      errors.sets = 'Sets must be between 1 and 50.'
    }

    const repsNum = Number(newWorkout.reps)
    if (newWorkout.reps === '' || isNaN(repsNum) || repsNum < 1 || repsNum > 500) {
      errors.reps = 'Reps must be between 1 and 500.'
    }

    const durationNum = Number(newWorkout.durationMinutes)
    if (newWorkout.durationMinutes === '' || isNaN(durationNum) || durationNum < 1 || durationNum > 1440) {
      errors.durationMinutes = 'Duration must be between 1 and 1440 minutes.'
    }

    const caloriesNum = Number(newWorkout.calories)
    if (newWorkout.calories === '' || isNaN(caloriesNum) || caloriesNum < 1 || caloriesNum > 10000) {
      errors.calories = 'Calories must be between 1 and 10,000 kcal.'
    }

    setModalErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleCreateWorkout = async (e) => {
    e.preventDefault()
    setWorkoutError(null)

    if (!validateWorkoutForm()) {
      return
    }

    setSubmittingWorkout(true)

    try {
      const res = await apiFetch('/workouts', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({
          type: newWorkout.type.trim(),
          sets: Number(newWorkout.sets),
          reps: Number(newWorkout.reps),
          durationMinutes: Number(newWorkout.durationMinutes),
          calories: Number(newWorkout.calories)
        })
      })

      if (!res.ok) {
        const errorData = await res.json().catch(() => null)
        throw new Error(errorData?.message || 'Failed to create workout.')
      }

      const created = await res.json()
      setWorkouts(prev => [created, ...prev])
      setShowAddModal(false)
      setModalErrors({})
      setSuccessMessage(`Logged "${created.type}" successfully!`)
      setTimeout(() => setSuccessMessage(null), 4000)

      // Reset form to sensible defaults
      setNewWorkout({
        type: 'Running',
        sets: 3,
        reps: 12,
        durationMinutes: 30,
        calories: 250
      })
    } catch (err) {
      setWorkoutError(err.message || 'Could not log workout.')
    } finally {
      setSubmittingWorkout(false)
    }
  }

  const handleDeleteWorkout = async (id, workoutType) => {
    try {
      const res = await apiFetch(`/workouts/${id}`, {
        method: 'DELETE',
        headers: {
          'Authorization': `Bearer ${token}`
        }
      })

      if (res.ok || res.status === 204) {
        setWorkouts(prev => prev.filter(w => w.id !== id))
        setSuccessMessage(`Workout "${workoutType}" deleted.`)
        setTimeout(() => setSuccessMessage(null), 3000)
      } else {
        throw new Error('Could not delete workout.')
      }
    } catch (err) {
      setWorkoutError(err.message || 'Error deleting workout.')
    }
  }

  const totalCalories = workouts.reduce((sum, w) => sum + (w.calories || 0), 0)
  const totalMinutes = workouts.reduce((sum, w) => sum + (w.durationMinutes || 0), 0)

  return (
    <div className="min-h-screen bg-[#0B0B0F] text-slate-100 selection:bg-[#FF4D4D] selection:text-white pb-16">
      {/* Background Ambient Glows */}
      <div className="fixed inset-0 pointer-events-none overflow-hidden" aria-hidden="true">
        <div className="absolute top-0 right-1/4 w-[600px] h-[600px] bg-[#FF4D4D]/10 rounded-full blur-[160px]" />
        <div className="absolute top-1/2 left-0 w-[500px] h-[500px] bg-[#FF7A45]/8 rounded-full blur-[140px]" />
      </div>

      <div className="relative max-w-6xl mx-auto px-4 sm:px-6 z-10">
        {/* Navigation Bar */}
        <header className="flex flex-wrap items-center justify-between gap-4 py-5 sm:py-6 border-b border-white/[0.06] mb-6 sm:mb-10">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-2xl bg-gradient-to-tr from-[#FF4D4D] to-[#FF7A45] p-0.5 shadow-lg shadow-[#FF4D4D]/25 shrink-0">
              <div className="w-full h-full bg-[#1C1C22] rounded-[14px] flex items-center justify-center">
                <Flame className="w-5 h-5 text-[#FF4D4D] fill-[#FF4D4D]/20" aria-hidden="true" />
              </div>
            </div>
            <div>
              <span className="text-xl font-extrabold tracking-tight text-white">
                Fit<span className="gradient-text">Track</span>
              </span>
              <span className="hidden sm:inline-block ml-2 text-[10px] font-semibold uppercase tracking-wider px-2 py-0.5 rounded-full bg-white/[0.05] text-[#A1A1AA] border border-white/[0.08]">
                Dashboard
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2 sm:gap-3">
            <Link
              to="/profile"
              className="min-h-[44px] flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs sm:text-sm font-semibold text-white bg-[#1C1C22] hover:bg-[#25252D] border border-white/[0.08] hover:border-[#FF4D4D]/40 transition-all cursor-pointer group focus-visible:ring-2 focus-visible:ring-[#FF4D4D]"
            >
              <div className="w-7 h-7 rounded-lg bg-gradient-to-tr from-[#FF4D4D]/20 to-[#FF7A45]/20 text-[#FF4D4D] flex items-center justify-center font-bold text-xs group-hover:bg-[#FF4D4D] group-hover:text-white transition-all">
                {user?.name ? user.name[0].toUpperCase() : 'U'}
              </div>
              <span className="font-semibold">Profile</span>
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
          message={workoutError}
          onClose={() => setWorkoutError(null)}
        />
        <Alert
          type="success"
          message={successMessage}
          onClose={() => setSuccessMessage(null)}
        />

        {/* Hero Welcome Card */}
        <div className="card-panel-glow p-6 sm:p-9 mb-8 relative overflow-hidden">
          <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-6">
            <div className="min-w-0">
              <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#FF4D4D]/10 border border-[#FF4D4D]/25 text-[#FF4D4D] text-xs font-bold mb-3">
                <Sparkles className="w-3.5 h-3.5" aria-hidden="true" />
                <span>JWT Authentication Active</span>
              </div>
              <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight truncate">
                Welcome, {user?.name || 'Athlete'}!
              </h1>
              <p className="text-[#A1A1AA] text-sm sm:text-base mt-1.5 max-w-xl leading-relaxed">
                Track your daily workout sessions, monitor caloric output, and achieve your personal fitness targets.
              </p>
            </div>

            <button
              type="button"
              onClick={() => {
                setModalErrors({})
                setShowAddModal(true)
              }}
              className="gradient-btn min-h-[44px] py-3 px-5 rounded-xl text-sm font-bold flex items-center justify-center gap-2 shrink-0 cursor-pointer focus-visible:ring-2 focus-visible:ring-[#FF4D4D]"
            >
              <Plus className="w-4 h-4" aria-hidden="true" />
              <span>Log Workout</span>
            </button>
          </div>
        </div>

        {/* Metric Cards Grid: 1 col on small phones (360px), 2 on larger phones/tablets (390px+), 4 on desktop (1024px+) */}
        <div className="grid grid-cols-1 min-[380px]:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-5 mb-8">
          {loadingWorkouts ? (
            <>
              <StatCardSkeleton />
              <StatCardSkeleton />
              <StatCardSkeleton />
              <StatCardSkeleton />
            </>
          ) : (
            <>
              <div className="card-panel p-5 sm:p-6 border border-white/[0.07] hover:border-white/[0.12] transition-colors flex flex-col justify-between">
                <div className="flex items-center justify-between mb-3">
                  <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Total Workouts</span>
                  <div className="w-9 h-9 rounded-xl bg-[#FF4D4D]/10 text-[#FF4D4D] flex items-center justify-center shrink-0">
                    <Dumbbell className="w-4 h-4" aria-hidden="true" />
                  </div>
                </div>
                <div>
                  <div className="text-2xl sm:text-3xl font-extrabold text-white">{workouts.length}</div>
                  <div className="text-xs text-[#A1A1AA] mt-1">Logged sessions</div>
                </div>
              </div>

              <div className="card-panel p-5 sm:p-6 border border-white/[0.07] hover:border-white/[0.12] transition-colors flex flex-col justify-between">
                <div className="flex items-center justify-between mb-3">
                  <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Calories Burned</span>
                  <div className="w-9 h-9 rounded-xl bg-[#FF7A45]/10 text-[#FF7A45] flex items-center justify-center shrink-0">
                    <Flame className="w-4 h-4" aria-hidden="true" />
                  </div>
                </div>
                <div>
                  <div className="text-2xl sm:text-3xl font-extrabold text-white">
                    {totalCalories} <span className="text-sm font-normal text-[#A1A1AA]">kcal</span>
                  </div>
                  <div className="text-xs text-[#A1A1AA] mt-1">Total recorded expenditure</div>
                </div>
              </div>

              <div className="card-panel p-5 sm:p-6 border border-white/[0.07] hover:border-white/[0.12] transition-colors flex flex-col justify-between">
                <div className="flex items-center justify-between mb-3">
                  <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Active Time</span>
                  <div className="w-9 h-9 rounded-xl bg-orange-500/10 text-orange-400 flex items-center justify-center shrink-0">
                    <Clock className="w-4 h-4" aria-hidden="true" />
                  </div>
                </div>
                <div>
                  <div className="text-2xl sm:text-3xl font-extrabold text-white">
                    {totalMinutes} <span className="text-sm font-normal text-[#A1A1AA]">min</span>
                  </div>
                  <div className="text-xs text-[#A1A1AA] mt-1">Time spent training</div>
                </div>
              </div>

              <div className="card-panel p-5 sm:p-6 border border-white/[0.07] hover:border-white/[0.12] transition-colors flex flex-col justify-between">
                <div className="flex items-center justify-between mb-3">
                  <span className="text-xs font-semibold text-[#A1A1AA] uppercase tracking-wider">Security Status</span>
                  <div className="w-9 h-9 rounded-xl bg-emerald-500/10 text-emerald-400 flex items-center justify-center shrink-0">
                    <ShieldCheck className="w-4 h-4" aria-hidden="true" />
                  </div>
                </div>
                <div>
                  <div className="text-sm sm:text-base font-bold text-emerald-400 flex items-center gap-1.5 truncate">
                    <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0" aria-hidden="true" />
                    <span>Token Active</span>
                  </div>
                  <div className="text-xs text-[#A1A1AA] mt-1 truncate">User ID: #{user?.userId || 'N/A'}</div>
                </div>
              </div>
            </>
          )}
        </div>

        {/* Weekly Workout Goal Tracker */}
        <WeeklyProgressBar workouts={workouts} weeklyTarget={profile?.weeklyTarget} />

        {/* Historical Body Weight Progress Line Chart */}
        <WeightProgressChart logs={progressLogs} onAddLog={handleAddProgressLog} saving={savingProgress} />

        {/* Live Workouts Section */}
        <div className="card-panel p-5 sm:p-8 mb-8 border border-white/[0.07]">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
            <div>
              <h2 className="text-lg sm:text-xl font-bold text-white tracking-tight">Your Recent Workouts</h2>
              <p className="text-xs text-[#A1A1AA] mt-0.5">
                Saved records scoped to your account
              </p>
            </div>

            <button
              type="button"
              onClick={() => {
                setModalErrors({})
                setShowAddModal(true)
              }}
              className="min-h-[44px] px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold text-white bg-[#25252D] hover:bg-[#2C2C36] border border-white/[0.1] transition-colors flex items-center gap-1.5 cursor-pointer focus-visible:ring-2 focus-visible:ring-[#FF4D4D]"
            >
              <Plus className="w-3.5 h-3.5 text-[#FF7A45]" aria-hidden="true" />
              <span>New Workout</span>
            </button>
          </div>

          {loadingWorkouts ? (
            <div className="grid grid-cols-1 min-[380px]:grid-cols-2 lg:grid-cols-4 gap-4">
              <WorkoutCardSkeleton />
              <WorkoutCardSkeleton />
              <WorkoutCardSkeleton />
              <WorkoutCardSkeleton />
            </div>
          ) : workouts.length === 0 ? (
            <EmptyState
              onAddWorkout={() => {
                setModalErrors({})
                setShowAddModal(true)
              }}
            />
          ) : (
            /* Workout cards: 1 col on small phones (360px), 2 on larger phones/tablets (390px+), 4 on desktop (1024px+) */
            <div className="grid grid-cols-1 min-[380px]:grid-cols-2 lg:grid-cols-4 gap-4">
              {workouts.map(item => (
                <div
                  key={item.id}
                  className="p-4 sm:p-5 rounded-2xl bg-[#121217] border border-white/[0.05] hover:border-[#FF4D4D]/30 transition-all group flex flex-col justify-between min-w-0"
                >
                  <div className="flex items-start justify-between gap-2 mb-3">
                    <div className="flex items-center gap-2.5 sm:gap-3 min-w-0">
                      <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-[#FF4D4D]/20 to-[#FF7A45]/20 text-[#FF4D4D] flex items-center justify-center font-bold shrink-0">
                        <Dumbbell className="w-5 h-5" aria-hidden="true" />
                      </div>
                      <div className="min-w-0">
                        <h3 className="font-bold text-white text-sm truncate">{item.type}</h3>
                        <span className="text-[11px] text-[#A1A1AA] flex items-center gap-1 mt-0.5 truncate">
                          <Calendar className="w-3 h-3 shrink-0" aria-hidden="true" />
                          <span>{item.date || 'Today'}</span>
                        </span>
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => handleDeleteWorkout(item.id, item.type)}
                      aria-label={`Delete ${item.type} workout`}
                      className="min-w-[44px] min-h-[44px] -mr-2 -mt-2 flex items-center justify-center rounded-lg text-[#A1A1AA] hover:text-red-400 hover:bg-red-500/10 transition-colors cursor-pointer focus-visible:ring-2 focus-visible:ring-red-400"
                    >
                      <Trash2 className="w-4 h-4" aria-hidden="true" />
                    </button>
                  </div>

                  <div className="grid grid-cols-4 gap-1 sm:gap-1.5 pt-3 border-t border-white/[0.05] text-center">
                    <div className="min-w-0">
                      <div className="text-[10px] text-[#A1A1AA] uppercase font-semibold truncate">Sets</div>
                      <div className="text-xs sm:text-sm font-bold text-white truncate">{item.sets ?? '-'}</div>
                    </div>
                    <div className="min-w-0">
                      <div className="text-[10px] text-[#A1A1AA] uppercase font-semibold truncate">Reps</div>
                      <div className="text-xs sm:text-sm font-bold text-white truncate">{item.reps ?? '-'}</div>
                    </div>
                    <div className="min-w-0">
                      <div className="text-[10px] text-[#A1A1AA] uppercase font-semibold truncate">Mins</div>
                      <div className="text-xs sm:text-sm font-bold text-white truncate">{item.durationMinutes ?? '-'}</div>
                    </div>
                    <div className="min-w-0">
                      <div className="text-[10px] text-[#A1A1AA] uppercase font-semibold truncate">Kcal</div>
                      <div className="text-xs sm:text-sm font-bold text-[#FF7A45] truncate">{item.calories ? `${item.calories}` : '-'}</div>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Add Workout Modal */}
      {showAddModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm animate-in fade-in duration-150 overflow-y-auto"
          onClick={(e) => {
            if (e.target === e.currentTarget && !submittingWorkout) setShowAddModal(false)
          }}
        >
          <div className="card-panel-glow w-full max-w-md p-6 sm:p-8 bg-[#1C1C22] border border-white/[0.1] my-auto">
            <div className="flex items-center justify-between mb-5">
              <h3 id="modal-title" className="text-lg font-bold text-white">Log New Workout</h3>
              <button
                type="button"
                onClick={() => setShowAddModal(false)}
                disabled={submittingWorkout}
                aria-label="Close modal"
                className="min-w-[44px] min-h-[44px] flex items-center justify-center -mr-2 text-[#A1A1AA] hover:text-white rounded-lg hover:bg-white/10 transition-colors cursor-pointer"
              >
                <X className="w-5 h-5" aria-hidden="true" />
              </button>
            </div>

            <form onSubmit={handleCreateWorkout} className="space-y-4" noValidate>
              <div>
                <label htmlFor="workout-type" className="block text-xs font-semibold text-[#D1D5DB] uppercase mb-1.5">
                  Workout Name / Type <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                </label>
                <input
                  id="workout-type"
                  type="text"
                  required
                  value={newWorkout.type}
                  onChange={e => {
                    setNewWorkout(prev => ({ ...prev, type: e.target.value }))
                    if (modalErrors.type) {
                      setModalErrors(prev => ({ ...prev, type: undefined }))
                    }
                  }}
                  placeholder="e.g. Bench Press, HIIT, Running"
                  aria-invalid={Boolean(modalErrors.type)}
                  aria-describedby={modalErrors.type ? 'workout-type-error' : undefined}
                  className={`w-full min-h-[44px] px-3.5 py-2.5 bg-[#121217] border rounded-xl text-white text-sm focus:outline-none transition-colors ${
                    modalErrors.type ? 'border-red-500' : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                  }`}
                />
                {modalErrors.type && (
                  <p id="workout-type-error" className="text-xs text-red-400 mt-1 font-medium">
                    {modalErrors.type}
                  </p>
                )}
              </div>

              <div className="grid grid-cols-1 min-[340px]:grid-cols-2 gap-3">
                <div>
                  <label htmlFor="workout-sets" className="block text-xs font-semibold text-[#D1D5DB] uppercase mb-1.5">
                    Sets <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                  </label>
                  <input
                    id="workout-sets"
                    type="number"
                    min="1"
                    max="50"
                    required
                    value={newWorkout.sets}
                    onChange={e => {
                      setNewWorkout(prev => ({ ...prev, sets: e.target.value }))
                      if (modalErrors.sets) {
                        setModalErrors(prev => ({ ...prev, sets: undefined }))
                      }
                    }}
                    aria-invalid={Boolean(modalErrors.sets)}
                    aria-describedby={modalErrors.sets ? 'workout-sets-error' : undefined}
                    className={`w-full min-h-[44px] px-3.5 py-2.5 bg-[#121217] border rounded-xl text-white text-sm focus:outline-none transition-colors ${
                      modalErrors.sets ? 'border-red-500' : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                    }`}
                  />
                  {modalErrors.sets && (
                    <p id="workout-sets-error" className="text-xs text-red-400 mt-1 font-medium">
                      {modalErrors.sets}
                    </p>
                  )}
                </div>

                <div>
                  <label htmlFor="workout-reps" className="block text-xs font-semibold text-[#D1D5DB] uppercase mb-1.5">
                    Reps <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                  </label>
                  <input
                    id="workout-reps"
                    type="number"
                    min="1"
                    max="500"
                    required
                    value={newWorkout.reps}
                    onChange={e => {
                      setNewWorkout(prev => ({ ...prev, reps: e.target.value }))
                      if (modalErrors.reps) {
                        setModalErrors(prev => ({ ...prev, reps: undefined }))
                      }
                    }}
                    aria-invalid={Boolean(modalErrors.reps)}
                    aria-describedby={modalErrors.reps ? 'workout-reps-error' : undefined}
                    className={`w-full min-h-[44px] px-3.5 py-2.5 bg-[#121217] border rounded-xl text-white text-sm focus:outline-none transition-colors ${
                      modalErrors.reps ? 'border-red-500' : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                    }`}
                  />
                  {modalErrors.reps && (
                    <p id="workout-reps-error" className="text-xs text-red-400 mt-1 font-medium">
                      {modalErrors.reps}
                    </p>
                  )}
                </div>
              </div>

              <div className="grid grid-cols-1 min-[340px]:grid-cols-2 gap-3">
                <div>
                  <label htmlFor="workout-duration" className="block text-xs font-semibold text-[#D1D5DB] uppercase mb-1.5">
                    Duration (mins) <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                  </label>
                  <input
                    id="workout-duration"
                    type="number"
                    min="1"
                    max="1440"
                    required
                    value={newWorkout.durationMinutes}
                    onChange={e => {
                      setNewWorkout(prev => ({ ...prev, durationMinutes: e.target.value }))
                      if (modalErrors.durationMinutes) {
                        setModalErrors(prev => ({ ...prev, durationMinutes: undefined }))
                      }
                    }}
                    aria-invalid={Boolean(modalErrors.durationMinutes)}
                    aria-describedby={modalErrors.durationMinutes ? 'workout-duration-error' : undefined}
                    className={`w-full min-h-[44px] px-3.5 py-2.5 bg-[#121217] border rounded-xl text-white text-sm focus:outline-none transition-colors ${
                      modalErrors.durationMinutes ? 'border-red-500' : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                    }`}
                  />
                  {modalErrors.durationMinutes && (
                    <p id="workout-duration-error" className="text-xs text-red-400 mt-1 font-medium">
                      {modalErrors.durationMinutes}
                    </p>
                  )}
                </div>

                <div>
                  <label htmlFor="workout-calories" className="block text-xs font-semibold text-[#D1D5DB] uppercase mb-1.5">
                    Calories (kcal) <span className="text-[#FF4D4D]" aria-hidden="true">*</span>
                  </label>
                  <input
                    id="workout-calories"
                    type="number"
                    min="1"
                    max="10000"
                    required
                    value={newWorkout.calories}
                    onChange={e => {
                      setNewWorkout(prev => ({ ...prev, calories: e.target.value }))
                      if (modalErrors.calories) {
                        setModalErrors(prev => ({ ...prev, calories: undefined }))
                      }
                    }}
                    aria-invalid={Boolean(modalErrors.calories)}
                    aria-describedby={modalErrors.calories ? 'workout-calories-error' : undefined}
                    className={`w-full min-h-[44px] px-3.5 py-2.5 bg-[#121217] border rounded-xl text-white text-sm focus:outline-none transition-colors ${
                      modalErrors.calories ? 'border-red-500' : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                    }`}
                  />
                  {modalErrors.calories && (
                    <p id="workout-calories-error" className="text-xs text-red-400 mt-1 font-medium">
                      {modalErrors.calories}
                    </p>
                  )}
                </div>
              </div>

              <div className="pt-3 flex gap-3">
                <button
                  type="button"
                  disabled={submittingWorkout}
                  onClick={() => setShowAddModal(false)}
                  className="flex-1 min-h-[44px] py-2.5 rounded-xl text-xs sm:text-sm font-semibold text-[#A1A1AA] hover:text-white bg-[#121217] border border-white/[0.06] cursor-pointer disabled:opacity-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingWorkout}
                  className="flex-1 min-h-[44px] gradient-btn py-2.5 rounded-xl text-xs sm:text-sm font-bold cursor-pointer disabled:opacity-50 flex items-center justify-center gap-2"
                >
                  {submittingWorkout ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" />
                      <span>Saving...</span>
                    </>
                  ) : (
                    <span>Save Workout</span>
                  )}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
