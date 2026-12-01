import React from 'react'
import { Link } from 'react-router-dom'
import { Target, CheckCircle2, Trophy, ArrowRight } from 'lucide-react'

/**
 * Calculates how many workouts were logged in the current calendar week (Monday to Sunday).
 *
 * @param {Array<{ date: string }>} workouts 
 * @returns {number}
 */
function countWorkoutsThisWeek(workouts = []) {
  if (!workouts || workouts.length === 0) return 0

  const now = new Date()
  const currentDay = now.getDay() // 0 is Sunday, 1 is Monday, ...
  const distanceToMonday = (currentDay + 6) % 7

  const monday = new Date(now)
  monday.setDate(now.getDate() - distanceToMonday)
  monday.setHours(0, 0, 0, 0)

  const nextMonday = new Date(monday)
  nextMonday.setDate(monday.getDate() + 7)

  return workouts.filter(w => {
    if (!w.date) return false
    const d = new Date(w.date + 'T00:00:00')
    return d >= monday && d < nextMonday
  }).length
}

/**
 * Progress bar widget displaying weekly workout completions against target from athlete profile.
 *
 * @param {Array<object>} workouts List of all recorded user workouts
 * @param {number|null} weeklyTarget Configured target sessions per week from profile
 */
export default function WeeklyProgressBar({ workouts = [], weeklyTarget }) {
  const effectiveTarget = weeklyTarget && weeklyTarget > 0 ? weeklyTarget : 4
  const isCustomTarget = Boolean(weeklyTarget && weeklyTarget > 0)
  const completedThisWeek = countWorkoutsThisWeek(workouts)
  const percentage = Math.min(100, Math.round((completedThisWeek / effectiveTarget) * 100))
  const isGoalReached = completedThisWeek >= effectiveTarget

  return (
    <div className="card-panel p-5 sm:p-6 border border-white/[0.08] mb-8">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-[#FF4D4D]/20 to-[#FF7A45]/20 text-[#FF4D4D] flex items-center justify-center font-bold shrink-0">
            {isGoalReached ? (
              <Trophy className="w-4 h-4 text-[#FF7A45]" aria-hidden="true" />
            ) : (
              <Target className="w-4 h-4 text-[#FF4D4D]" aria-hidden="true" />
            )}
          </div>
          <div>
            <h2 className="text-base sm:text-lg font-bold text-white tracking-tight">This Week's Progress</h2>
            <p className="text-xs text-[#A1A1AA]">
              {isCustomTarget
                ? `Profile target: ${effectiveTarget} sessions/week`
                : 'Default target: 4 sessions/week (set target in Profile)'}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          {isGoalReached ? (
            <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full text-xs font-bold bg-emerald-500/10 border border-emerald-500/25 text-emerald-400">
              <CheckCircle2 className="w-3.5 h-3.5" aria-hidden="true" />
              <span>Goal Reached!</span>
            </span>
          ) : (
            <span className="text-xs font-bold text-[#FF7A45] bg-[#FF7A45]/10 px-2.5 py-1 rounded-full border border-[#FF7A45]/20">
              {percentage}% Complete
            </span>
          )}
        </div>
      </div>

      {/* Progress Track */}
      <div className="mt-3">
        <div className="w-full h-3.5 bg-[#121217] rounded-full overflow-hidden p-0.5 border border-white/[0.06]">
          <div
            role="progressbar"
            aria-valuenow={completedThisWeek}
            aria-valuemin={0}
            aria-valuemax={effectiveTarget}
            aria-label="Workouts completed this week"
            style={{ width: `${percentage}%` }}
            className={`h-full rounded-full transition-all duration-500 ease-out ${
              isGoalReached
                ? 'bg-gradient-to-r from-emerald-500 to-teal-400 shadow-md shadow-emerald-500/20'
                : 'bg-gradient-to-r from-[#FF4D4D] to-[#FF7A45] shadow-md shadow-[#FF4D4D]/25'
            }`}
          />
        </div>

        <div className="flex items-center justify-between text-xs text-[#A1A1AA] mt-2 font-medium">
          <span>
            <strong className="text-white">{completedThisWeek}</strong> of{' '}
            <strong className="text-white">{effectiveTarget}</strong> workouts completed
          </span>
          {!isCustomTarget && (
            <Link
              to="/profile"
              className="inline-flex items-center gap-1 text-xs text-[#FF7A45] hover:text-[#FF4D4D] transition-colors"
            >
              <span>Set weekly target</span>
              <ArrowRight className="w-3 h-3" aria-hidden="true" />
            </Link>
          )}
        </div>
      </div>
    </div>
  )
}
