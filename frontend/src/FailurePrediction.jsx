import { authFetch } from './api'

import { useCallback, useEffect, useState } from 'react'
import {
  Activity,
  AlertTriangle,
  BrainCircuit,
  CheckCircle2,
  Clock3,
  RefreshCw,
  Search,
  ShieldCheck,
  TrendingUp,
} from 'lucide-react'

const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

function getRisk(data) {
  const result = data?.data || data?.prediction || data

  const score = Number(
    result?.riskScore ??
    result?.risk_score ??
    result?.failureRisk ??
    result?.failure_risk ??
    result?.score
  )

  const label = String(
    result?.riskLevel ??
    result?.risk_level ??
    result?.risk ??
    result?.level ??
    ''
  ).toUpperCase()

  if (Number.isFinite(score) && score >= 0 && score <= 100) {
    return {
      score,
      level: score >= 75 ? 'HIGH' : score >= 40 ? 'MEDIUM' : 'LOW',
    }
  }

  if (label.includes('HIGH') || label.includes('CRITICAL')) {
    return { score: null, level: 'HIGH' }
  }

  if (label.includes('MEDIUM') || label.includes('MODERATE')) {
    return { score: null, level: 'MEDIUM' }
  }

  if (label.includes('LOW')) {
    return { score: null, level: 'LOW' }
  }

  return { score: null, level: 'UNKNOWN' }
}

export default function FailurePredictionPage() {
  const [predictions, setPredictions] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [expanded, setExpanded] = useState(null)

  const loadPredictions = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const logsResponse = await authFetch(`${API_BASE}/api/logs`)

      if (!logsResponse.ok) {
        throw new Error(`Logs API returned HTTP ${logsResponse.status}`)
      }

      const logsData = await logsResponse.json()

      const logs = Array.isArray(logsData)
        ? logsData
        : logsData.content || logsData.logs || logsData.data || []

      const applications = [
        ...new Set(logs.map(log => log.application).filter(Boolean)),
      ]

      const results = await Promise.all(
        applications.map(async application => {
          try {
            const response = await authFetch(
              `${API_BASE}/api/ai/predict/${encodeURIComponent(application)}`
            )

            const text = await response.text()

            let data

            try {
              data = JSON.parse(text)
            } catch {
              data = { response: text }
            }

            if (!response.ok) {
              throw new Error(`HTTP ${response.status}: ${text}`)
            }

            return {
              application,
              success: true,
              data,
              ...getRisk(data),
            }
          } catch (err) {
            return {
              application,
              success: false,
              error: err.message,
              level: 'UNKNOWN',
              score: null,
            }
          }
        })
      )

      setPredictions(results)
    } catch (err) {
      setError(err.message || 'Unable to retrieve prediction data')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    const initialLoad = window.setTimeout(() => {
      loadPredictions()
    }, 0)

    const timer = window.setInterval(() => {
      loadPredictions()
    }, 30000)

    return () => {
      window.clearTimeout(initialLoad)
      window.clearInterval(timer)
    }
  }, [loadPredictions])

  const filtered = predictions.filter(item =>
    item.application.toLowerCase().includes(search.toLowerCase())
  )

  const high = predictions.filter(item => item.level === 'HIGH').length
  const medium = predictions.filter(item => item.level === 'MEDIUM').length
  const low = predictions.filter(item => item.level === 'LOW').length

  const styles = {
    HIGH: 'border-rose-500/30 bg-rose-500/10 text-rose-400',
    MEDIUM: 'border-amber-500/30 bg-amber-500/10 text-amber-400',
    LOW: 'border-emerald-500/30 bg-emerald-500/10 text-emerald-400',
    UNKNOWN: 'border-slate-600 bg-slate-800 text-slate-400',
  }

  return (
    <div className="space-y-7 pb-10">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <div className="mb-3 flex items-center gap-2 text-xs font-bold tracking-[0.2em] text-violet-400">
            <BrainCircuit size={16} />
            INTELLIGENCE / PREDICTIVE ANALYTICS
          </div>

          <h1 className="text-3xl font-bold text-white">
            Failure <span className="text-violet-400">Prediction</span>
          </h1>

          <p className="mt-2 text-sm text-slate-400">
            Assess application failure risk using the connected AI prediction service.
          </p>
        </div>

        <button
          onClick={loadPredictions}
          disabled={loading}
          className="flex items-center gap-2 rounded-xl border border-slate-700 bg-slate-900 px-4 py-3 text-sm text-white hover:border-violet-500 disabled:opacity-50"
        >
          <RefreshCw size={16} className={loading ? 'animate-spin' : ''} />
          Refresh predictions
        </button>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-500/30 bg-rose-500/10 p-4 text-sm text-rose-300">
          Prediction service error: {error}
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {[
          {
            label: 'APPLICATIONS ANALYSED',
            value: predictions.length,
            icon: Activity,
            color: 'text-violet-400',
          },
          {
            label: 'HIGH RISK',
            value: high,
            icon: AlertTriangle,
            color: 'text-rose-400',
          },
          {
            label: 'MEDIUM RISK',
            value: medium,
            icon: TrendingUp,
            color: 'text-amber-400',
          },
          {
            label: 'LOW RISK',
            value: low,
            icon: ShieldCheck,
            color: 'text-emerald-400',
          },
        ].map(card => {
          const Icon = card.icon

          return (
            <div
              key={card.label}
              className="rounded-2xl border border-slate-800 bg-slate-900/80 p-5"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs tracking-wide text-slate-400">
                  {card.label}
                </span>
                <Icon size={19} className={card.color} />
              </div>

              <div className={`mt-5 text-3xl font-bold ${card.color}`}>
                {card.value}
              </div>
            </div>
          )
        })}
      </div>

      <div className="rounded-2xl border border-violet-500/20 bg-violet-500/10 p-5">
        <div className="flex items-start gap-3">
          <BrainCircuit className="mt-1 text-violet-400" size={22} />
          <div>
            <h2 className="font-semibold text-white">
              Predictive Intelligence Engine
            </h2>
            <p className="mt-2 text-sm leading-6 text-slate-300">
              INCIDENTRA AI requests application risk assessments from its
              backend prediction service. Results shown here are based on
              the response returned by that service.
            </p>
          </div>
        </div>
      </div>

      <div className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/80">
        <div className="border-b border-slate-800 p-5">
          <h2 className="font-semibold text-white">
            Application Risk Assessments
          </h2>

          <p className="mt-1 text-xs text-slate-400">
            Prediction results retrieved from the Java AI API.
          </p>

          <div className="mt-5 flex items-center gap-3 rounded-xl border border-slate-700 bg-slate-950/60 px-4">
            <Search size={17} className="text-slate-500" />
            <input
              value={search}
              onChange={event => setSearch(event.target.value)}
              placeholder="Search applications..."
              className="w-full bg-transparent py-3 text-sm text-white outline-none placeholder:text-slate-500"
            />
          </div>
        </div>

        <div className="divide-y divide-slate-800">
          {filtered.map(item => (
            <div key={item.application} className="p-5">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <h3 className="font-semibold text-white">
                    {item.application}
                  </h3>

                  <p className="mt-1 text-xs text-slate-500">
                    {item.success
                      ? 'Prediction API responded successfully'
                      : item.error}
                  </p>
                </div>

                <div className="flex items-center gap-3">
                  <span
                    className={`rounded-lg border px-3 py-1.5 text-xs font-bold ${styles[item.level]}`}
                  >
                    {item.level} RISK
                  </span>

                  <button
                    onClick={() =>
                      setExpanded(
                        expanded === item.application
                          ? null
                          : item.application
                      )
                    }
                    className="rounded-lg border border-slate-700 px-3 py-2 text-xs text-slate-300 hover:border-violet-500"
                  >
                    {expanded === item.application
                      ? 'Hide details'
                      : 'View details'}
                  </button>
                </div>
              </div>

              {item.score !== null && (
                <div className="mt-4">
                  <div className="mb-2 flex justify-between text-xs">
                    <span className="text-slate-400">Risk score</span>
                    <span className="text-white">{item.score}/100</span>
                  </div>

                  <div className="h-2 overflow-hidden rounded-full bg-slate-800">
                    <div
                      className={`h-full rounded-full ${
                        item.level === 'HIGH'
                          ? 'bg-rose-500'
                          : item.level === 'MEDIUM'
                            ? 'bg-amber-400'
                            : 'bg-emerald-400'
                      }`}
                      style={{
                        width: `${Math.max(0, Math.min(100, item.score))}%`,
                      }}
                    />
                  </div>
                </div>
              )}

              {expanded === item.application && (
                <pre className="mt-4 overflow-x-auto rounded-xl border border-slate-800 bg-slate-950 p-4 text-xs leading-6 text-cyan-300">
                  {JSON.stringify(
                    item.data || { error: item.error },
                    null,
                    2
                  )}
                </pre>
              )}
            </div>
          ))}

          {!loading && filtered.length === 0 && (
            <div className="p-12 text-center text-sm text-slate-400">
              No prediction results available.
            </div>
          )}

          {loading && (
            <div className="p-12 text-center text-sm text-slate-400">
              Loading application predictions...
            </div>
          )}
        </div>
      </div>

      <div className="flex items-center gap-3 rounded-xl border border-slate-800 bg-slate-900/60 p-4">
        <Clock3 size={17} className="text-cyan-400" />
        <p className="text-xs text-slate-400">
          Automatic refresh every 30 seconds.
        </p>
        <CheckCircle2 size={17} className="ml-auto text-emerald-400" />
      </div>
    </div>
  )
}
