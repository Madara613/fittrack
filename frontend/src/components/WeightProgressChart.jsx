import React, { useState } from 'react'
import { Scale, Plus, Calendar, TrendingDown, TrendingUp, Minus, Loader2 } from 'lucide-react'

/**
 * Responsive, dark-themed SVG line chart showing body weight progression over time,
 * accompanied by a form to log today's weight check-in.
 *
 * @param {Array<{ id: number, weight: number, date: string }>} logs Chronologically ordered weight logs
 * @param {(payload: { weight: number, date: string }) => Promise<void>} onAddLog Callback when logging new weight
 * @param {boolean} saving Whether weight submission is in progress
 */
export default function WeightProgressChart({ logs = [], onAddLog, saving = false }) {
  const todayStr = new Date().toISOString().split('T')[0]
  const [weightInput, setWeightInput] = useState('')
  const [dateInput, setDateInput] = useState(todayStr)
  const [formError, setFormError] = useState(null)
  const [hoveredPoint, setHoveredPoint] = useState(null)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setFormError(null)

    const weightNum = parseFloat(weightInput)
    if (isNaN(weightNum) || weightNum <= 0) {
      setFormError('Please enter a valid weight in kilograms.')
      return
    }
    if (weightNum < 20 || weightNum > 300) {
      setFormError('Weight must be between 20 kg and 300 kg.')
      return
    }

    try {
      await onAddLog({
        weight: weightNum,
        date: dateInput || todayStr
      })
      setWeightInput('')
      setDateInput(todayStr)
    } catch (err) {
      setFormError(err.message || 'Could not record weight check-in.')
    }
  }

  // Calculate chart boundaries and SVG path coordinates
  const hasData = logs && logs.length > 0
  const weights = hasData ? logs.map(l => l.weight) : []
  const minWeight = hasData ? Math.floor(Math.min(...weights) - 1) : 60
  const maxWeight = hasData ? Math.ceil(Math.max(...weights) + 1) : 80
  const weightRange = maxWeight - minWeight || 1

  // Chart dimensions inside SVG viewBox
  const chartWidth = 560
  const chartHeight = 160
  const padLeft = 45
  const padRight = 25
  const padTop = 20
  const padBottom = 30
  const plotWidth = chartWidth - padLeft - padRight
  const plotHeight = chartHeight - padTop - padBottom

  // Map each log point to (x, y) coordinates
  const points = logs.map((log, index) => {
    const x = logs.length === 1
      ? padLeft + plotWidth / 2
      : padLeft + (index / (logs.length - 1)) * plotWidth
    const y = padTop + plotHeight - ((log.weight - minWeight) / weightRange) * plotHeight
    return { ...log, x, y }
  })

  // Build SVG path strings
  let pathD = ''
  let areaD = ''
  if (points.length === 1) {
    pathD = `M ${padLeft} ${points[0].y} L ${chartWidth - padRight} ${points[0].y}`
    areaD = `M ${padLeft} ${points[0].y} L ${chartWidth - padRight} ${points[0].y} L ${chartWidth - padRight} ${padTop + plotHeight} L ${padLeft} ${padTop + plotHeight} Z`
  } else if (points.length > 1) {
    pathD = points.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ')
    const first = points[0]
    const last = points[points.length - 1]
    const groundY = (padTop + plotHeight).toFixed(1)
    areaD = `${pathD} L ${last.x.toFixed(1)} ${groundY} L ${first.x.toFixed(1)} ${groundY} Z`
  }

  // Delta calculation (first log vs latest log)
  let weightDelta = null
  if (logs.length >= 2) {
    const firstW = logs[0].weight
    const lastW = logs[logs.length - 1].weight
    weightDelta = (lastW - firstW).toFixed(1)
  }

  const latestWeight = logs.length > 0 ? logs[logs.length - 1].weight : null

  return (
    <div className="card-panel p-5 sm:p-7 border border-white/[0.08] mb-8">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <h2 className="text-lg sm:text-xl font-bold text-white tracking-tight">Weight Progress</h2>
            {latestWeight && (
              <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-[#FF4D4D]/10 border border-[#FF4D4D]/25 text-[#FF4D4D]">
                Latest: {latestWeight} kg
              </span>
            )}
          </div>
          <p className="text-xs text-[#A1A1AA] mt-0.5">
            Body weight trend over time from your check-ins
          </p>
        </div>

        {weightDelta !== null && (
          <div className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#121217] border border-white/[0.06]">
            {Number(weightDelta) < 0 ? (
              <TrendingDown className="w-4 h-4 text-emerald-400" aria-hidden="true" />
            ) : Number(weightDelta) > 0 ? (
              <TrendingUp className="w-4 h-4 text-[#FF7A45]" aria-hidden="true" />
            ) : (
              <Minus className="w-4 h-4 text-[#A1A1AA]" aria-hidden="true" />
            )}
            <span className="text-xs font-bold text-white">
              {Number(weightDelta) > 0 ? `+${weightDelta}` : weightDelta} kg
            </span>
            <span className="text-[11px] text-[#A1A1AA]">overall</span>
          </div>
        )}
      </div>

      {/* SVG Line Chart */}
      <div className="relative w-full bg-[#121217] rounded-xl p-3 sm:p-4 border border-white/[0.05] overflow-hidden">
        {!hasData ? (
          <div className="py-12 text-center">
            <div className="w-12 h-12 rounded-2xl bg-[#FF4D4D]/10 text-[#FF4D4D] flex items-center justify-center mx-auto mb-3">
              <Scale className="w-6 h-6" aria-hidden="true" />
            </div>
            <h3 className="text-sm font-bold text-white">No weight logs recorded yet</h3>
            <p className="text-xs text-[#A1A1AA] max-w-xs mx-auto mt-1">
              Log your current body weight below to plot your progress chart over time.
            </p>
          </div>
        ) : (
          <div className="w-full overflow-x-auto">
            <svg
              viewBox={`0 0 ${chartWidth} ${chartHeight}`}
              className="w-full h-44 sm:h-52 select-none"
              preserveAspectRatio="none"
              aria-label="Weight progress line chart"
            >
              <defs>
                {/* Stroke Gradient */}
                <linearGradient id="weightLineGradient" x1="0%" y1="0%" x2="100%" y2="0%">
                  <stop offset="0%" stopColor="#FF4D4D" />
                  <stop offset="100%" stopColor="#FF7A45" />
                </linearGradient>

                {/* Fill Area Gradient */}
                <linearGradient id="weightAreaGradient" x1="0%" y1="0%" x2="0%" y2="100%">
                  <stop offset="0%" stopColor="#FF4D4D" stopOpacity="0.25" />
                  <stop offset="100%" stopColor="#FF7A45" stopOpacity="0.0" />
                </linearGradient>
              </defs>

              {/* Horizontal Reference Grid Lines */}
              {[minWeight, Math.round((minWeight + maxWeight) / 2), maxWeight].map((val, idx) => {
                const y = padTop + plotHeight - ((val - minWeight) / weightRange) * plotHeight
                return (
                  <g key={`grid-${idx}`}>
                    <line
                      x1={padLeft}
                      y1={y}
                      x2={chartWidth - padRight}
                      y2={y}
                      stroke="rgba(255, 255, 255, 0.08)"
                      strokeDasharray="3 3"
                      strokeWidth="1"
                    />
                    <text
                      x={padLeft - 8}
                      y={y + 3}
                      fill="#A1A1AA"
                      fontSize="9"
                      textAnchor="end"
                      fontFamily="inherit"
                    >
                      {val}kg
                    </text>
                  </g>
                )
              })}

              {/* Shaded Area */}
              {areaD && (
                <path d={areaD} fill="url(#weightAreaGradient)" />
              )}

              {/* Main Line */}
              {pathD && (
                <path
                  d={pathD}
                  fill="none"
                  stroke="url(#weightLineGradient)"
                  strokeWidth="3"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              )}

              {/* Data Point Markers */}
              {points.map((p, idx) => (
                <g key={`pt-${p.id || idx}`}>
                  <circle
                    cx={p.x}
                    cy={p.y}
                    r={hoveredPoint?.id === p.id ? 6 : 4}
                    fill="#1C1C22"
                    stroke="#FF4D4D"
                    strokeWidth="2.5"
                    className="cursor-pointer transition-all duration-150"
                    onMouseEnter={() => setHoveredPoint(p)}
                    onMouseLeave={() => setHoveredPoint(null)}
                  />
                  {/* Date labels on first and last point */}
                  {(idx === 0 || idx === points.length - 1) && (
                    <text
                      x={p.x}
                      y={chartHeight - 8}
                      fill="#A1A1AA"
                      fontSize="9"
                      textAnchor={idx === 0 ? 'start' : 'end'}
                    >
                      {p.date}
                    </text>
                  )}
                </g>
              ))}
            </svg>

            {/* Hover Tooltip Details */}
            {hoveredPoint && (
              <div className="text-center mt-1 text-xs text-slate-300">
                <span className="font-bold text-white">{hoveredPoint.weight} kg</span> on {hoveredPoint.date}
              </div>
            )}
          </div>
        )}
      </div>

      {/* Small Check-in Form */}
      <form onSubmit={handleSubmit} className="mt-5 pt-4 border-t border-white/[0.06]" noValidate>
        <div className="flex flex-col sm:flex-row items-stretch sm:items-end gap-3">
          <div className="flex-1">
            <label htmlFor="log-weight-input" className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-1.5">
              Today's Weight (kg) <span className="text-[#FF4D4D]">*</span>
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-[#A1A1AA]">
                <Scale className="w-4 h-4" aria-hidden="true" />
              </div>
              <input
                id="log-weight-input"
                type="number"
                step="0.1"
                min="20"
                max="300"
                required
                value={weightInput}
                onChange={(e) => {
                  setWeightInput(e.target.value)
                  if (formError) setFormError(null)
                }}
                placeholder="e.g. 74.5"
                aria-describedby={formError ? 'weight-form-error' : undefined}
                aria-invalid={Boolean(formError)}
                className={`w-full min-h-[44px] pl-9 pr-3 py-2.5 bg-[#121217] border rounded-xl text-white text-sm focus:outline-none transition-colors ${
                  formError ? 'border-red-500' : 'border-[#2A2A33] focus:border-[#FF4D4D]'
                }`}
              />
            </div>
          </div>

          <div className="w-full sm:w-44">
            <label htmlFor="log-date-input" className="block text-xs font-semibold text-[#D1D5DB] uppercase tracking-wider mb-1.5">
              Check-in Date
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-[#A1A1AA]">
                <Calendar className="w-4 h-4" aria-hidden="true" />
              </div>
              <input
                id="log-date-input"
                type="date"
                value={dateInput}
                onChange={(e) => setDateInput(e.target.value)}
                className="w-full min-h-[44px] pl-9 pr-3 py-2.5 bg-[#121217] border border-[#2A2A33] focus:border-[#FF4D4D] rounded-xl text-white text-sm focus:outline-none transition-colors"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={saving}
            className="gradient-btn min-h-[44px] px-5 py-2.5 rounded-xl text-xs sm:text-sm font-bold flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-50 shrink-0"
          >
            {saving ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" />
                <span>Recording...</span>
              </>
            ) : (
              <>
                <Plus className="w-4 h-4" aria-hidden="true" />
                <span>Log Weight</span>
              </>
            )}
          </button>
        </div>

        {formError && (
          <p id="weight-form-error" className="text-xs text-red-400 mt-2 font-medium">
            {formError}
          </p>
        )}
      </form>
    </div>
  )
}
