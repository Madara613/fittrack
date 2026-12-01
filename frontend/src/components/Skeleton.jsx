import React from 'react'

/**
 * Base shimmering skeleton block.
 */
export function SkeletonBlock({ className = '' }) {
  return (
    <div
      aria-hidden="true"
      className={`animate-pulse bg-[#25252D] rounded-lg ${className}`}
    />
  )
}

/**
 * Skeleton placeholder for dashboard metric stat cards.
 */
export function StatCardSkeleton() {
  return (
    <div className="card-panel p-6 border border-white/[0.07] flex flex-col justify-between h-[130px]" aria-hidden="true">
      <div className="flex items-center justify-between">
        <SkeletonBlock className="w-24 h-4" />
        <SkeletonBlock className="w-9 h-9 rounded-xl" />
      </div>
      <div>
        <SkeletonBlock className="w-20 h-7 mb-2" />
        <SkeletonBlock className="w-32 h-3" />
      </div>
    </div>
  )
}

/**
 * Skeleton placeholder for recent workout cards.
 */
export function WorkoutCardSkeleton() {
  return (
    <div className="p-5 rounded-2xl bg-[#121217] border border-white/[0.05] flex flex-col justify-between" aria-hidden="true">
      <div className="flex items-start justify-between mb-4">
        <div className="flex items-center gap-3">
          <SkeletonBlock className="w-10 h-10 rounded-xl" />
          <div>
            <SkeletonBlock className="w-32 h-4 mb-2" />
            <SkeletonBlock className="w-20 h-3" />
          </div>
        </div>
        <SkeletonBlock className="w-8 h-8 rounded-lg" />
      </div>

      <div className="grid grid-cols-4 gap-2 pt-3 border-t border-white/[0.05]">
        <div className="flex flex-col items-center gap-1.5">
          <SkeletonBlock className="w-8 h-2.5" />
          <SkeletonBlock className="w-10 h-4" />
        </div>
        <div className="flex flex-col items-center gap-1.5">
          <SkeletonBlock className="w-8 h-2.5" />
          <SkeletonBlock className="w-10 h-4" />
        </div>
        <div className="flex flex-col items-center gap-1.5">
          <SkeletonBlock className="w-8 h-2.5" />
          <SkeletonBlock className="w-10 h-4" />
        </div>
        <div className="flex flex-col items-center gap-1.5">
          <SkeletonBlock className="w-8 h-2.5" />
          <SkeletonBlock className="w-10 h-4" />
        </div>
      </div>
    </div>
  )
}

/**
 * Skeleton placeholder for profile form inputs.
 */
export function ProfileSkeleton() {
  return (
    <div className="space-y-6" aria-hidden="true">
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
        <div>
          <SkeletonBlock className="w-24 h-4 mb-2" />
          <SkeletonBlock className="w-full h-12 rounded-xl" />
        </div>
        <div>
          <SkeletonBlock className="w-32 h-4 mb-2" />
          <SkeletonBlock className="w-full h-12 rounded-xl" />
        </div>
        <div>
          <SkeletonBlock className="w-28 h-4 mb-2" />
          <SkeletonBlock className="w-full h-12 rounded-xl" />
        </div>
        <div>
          <SkeletonBlock className="w-36 h-4 mb-2" />
          <SkeletonBlock className="w-full h-12 rounded-xl" />
        </div>
      </div>
      <div className="pt-4 border-t border-white/[0.06] flex justify-end">
        <SkeletonBlock className="w-36 h-11 rounded-xl" />
      </div>
    </div>
  )
}
