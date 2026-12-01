import React from 'react'
import { Dumbbell, Plus } from 'lucide-react'

/**
 * Friendly empty state for the dashboard when no workouts have been recorded yet.
 *
 * @param {() => void} onAddWorkout Callback to open the workout creation modal
 */
export default function EmptyState({ onAddWorkout }) {
  return (
    <div className="text-center py-12 px-6 rounded-2xl bg-[#121217]/50 border border-dashed border-white/[0.08]">
      <div className="w-14 h-14 rounded-2xl bg-gradient-to-tr from-[#FF4D4D]/20 to-[#FF7A45]/20 text-[#FF4D4D] flex items-center justify-center mx-auto mb-4 shadow-lg shadow-[#FF4D4D]/10">
        <Dumbbell className="w-7 h-7" aria-hidden="true" />
      </div>
      <h3 className="text-lg font-bold text-white tracking-tight">No workouts recorded yet</h3>
      <p className="text-sm text-[#A1A1AA] max-w-sm mx-auto mt-1.5 mb-6 leading-relaxed">
        Your fitness journey begins today! Track your sets, reps, active minutes, and calories by logging your first workout.
      </p>
      <button
        type="button"
        onClick={onAddWorkout}
        className="gradient-btn min-h-[44px] py-2.5 px-5 rounded-xl text-sm font-bold inline-flex items-center justify-center gap-2 cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#FF4D4D] focus-visible:ring-offset-2 focus-visible:ring-offset-[#1C1C22]"
      >
        <Plus className="w-4 h-4" aria-hidden="true" />
        <span>Log Your First Workout</span>
      </button>
    </div>
  )
}
