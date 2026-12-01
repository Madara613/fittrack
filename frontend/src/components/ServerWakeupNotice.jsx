import React from 'react'
import { Loader2, Radio } from 'lucide-react'

/**
 * Notice banner displayed when a request takes longer than 4 seconds,
 * informing users that the free backend tier is spinning up from idle sleep.
 *
 * @param {boolean} visible Whether the wakeup notice should be displayed
 */
export default function ServerWakeupNotice({ visible }) {
  if (!visible) return null

  return (
    <div
      role="status"
      aria-live="polite"
      className="mb-6 p-4 rounded-xl bg-[#1C1C22] border border-[#FF7A45]/30 shadow-lg shadow-[#FF7A45]/10 flex items-start sm:items-center gap-3 animate-in fade-in duration-300"
    >
      <div className="relative shrink-0 flex items-center justify-center w-8 h-8 rounded-lg bg-[#FF7A45]/15 text-[#FF7A45]">
        <Loader2 className="w-4 h-4 animate-spin text-[#FF7A45]" aria-hidden="true" />
        <span className="absolute -top-1 -right-1 flex h-2.5 w-2.5">
          <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#FF4D4D] opacity-75"></span>
          <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-[#FF4D4D]"></span>
        </span>
      </div>

      <div className="flex-1 min-w-0">
        <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#FF7A45]">
          <Radio className="w-3.5 h-3.5" aria-hidden="true" />
          <span>Cold Start Detected</span>
        </div>
        <p className="text-sm font-medium text-slate-200 mt-0.5 leading-snug">
          Server is waking up, this can take up to a minute. Please hang tight!
        </p>
      </div>
    </div>
  )
}
