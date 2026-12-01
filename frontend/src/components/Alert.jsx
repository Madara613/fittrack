import React from 'react'
import { AlertCircle, CheckCircle2, X } from 'lucide-react'

/**
 * Reusable, accessible, dismissible alert banner.
 * Supports 'error' and 'success' types with WCAG AA compliant contrast.
 *
 * @param {string} type 'error' | 'success'
 * @param {string} message Alert text content
 * @param {() => void} [onClose] Callback when dismissed
 * @param {string} [id] Optional element ID for accessibility links
 */
export default function Alert({ type = 'error', message, onClose, id }) {
  if (!message) return null

  const isError = type === 'error'

  return (
    <div
      id={id}
      role={isError ? 'alert' : 'status'}
      aria-live="polite"
      className={`mb-6 p-4 rounded-xl border flex items-start gap-3 transition-all duration-200 ${
        isError
          ? 'bg-red-950/40 border-red-500/40 text-red-200'
          : 'bg-emerald-950/40 border-emerald-500/40 text-emerald-200'
      }`}
    >
      <div className="shrink-0 mt-0.5">
        {isError ? (
          <AlertCircle className="w-5 h-5 text-red-400" aria-hidden="true" />
        ) : (
          <CheckCircle2 className="w-5 h-5 text-emerald-400" aria-hidden="true" />
        )}
      </div>

      <div className="flex-1 text-sm font-medium leading-relaxed break-words">
        {message}
      </div>

      {onClose && (
        <button
          type="button"
          onClick={onClose}
          aria-label="Dismiss message"
          className="shrink-0 -mr-1 -mt-1 min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg text-slate-400 hover:text-white hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#FF4D4D] transition-colors cursor-pointer"
        >
          <X className="w-4 h-4" aria-hidden="true" />
        </button>
      )}
    </div>
  )
}
