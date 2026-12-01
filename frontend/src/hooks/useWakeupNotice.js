import { useState, useEffect } from 'react'
import { WAKEUP_THRESHOLD_MS } from '../api/config'

/**
 * Custom hook to detect when an asynchronous operation takes longer than the wake-up threshold (4 seconds).
 * Useful for notifying the user when the backend is waking up from idle state.
 *
 * @param {boolean} isLoading Whether a request is currently pending
 * @param {number} thresholdMs Delay in ms before declaring the request slow (default: 4000ms)
 * @returns {boolean} True if the request has been loading longer than thresholdMs
 */
export function useWakeupNotice(isLoading, thresholdMs = WAKEUP_THRESHOLD_MS) {
  const [isSlow, setIsSlow] = useState(false)

  useEffect(() => {
    if (!isLoading) return

    const timer = setTimeout(() => {
      setIsSlow(true)
    }, thresholdMs)

    return () => {
      clearTimeout(timer)
      setIsSlow(false)
    }
  }, [isLoading, thresholdMs])

  return isLoading && isSlow
}
