import { authFetch } from './api'
 
import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Activity,
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  Clock3,
  RefreshCw,
  Search,
  ShieldAlert,
  Zap,
} from 'lucide-react'

import { parseBackendDate, formatDateTime } from './utils/dateTime'

const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

function classifyLog(log, allLogs) {
  const message = String(log.message || '').toLowerCase()
  const level = String(log.level || '').toUpperCase()

  const failureKeywords = [
    'failed',
    'failure',
    'error',
    'exception',
    'timeout',
    'refused',
    'unavailable',
    'unauthorized',
    'denied',
    'crash',
    'down',
  ]

  const isFailure = failureKeywords.some(keyword =>
    message.includes(keyword),
  )

  const repeated = allLogs.filter(
    item =>
      String(item.application).toLowerCase() ===
        String(log.application).toLowerCase() &&
      String(item.message).toLowerCase() === message,
  ).length

  if (level === 'CRITICAL') {
    return {
      severity: 'Critical',
      reason: 'Critical application event detected',
      score: 98,
    }
  }

  if (
    isFailure &&
    (repeated >= 3 ||
      message.includes('database connection failed') ||
      message.includes('connection timeout'))
  ) {
    return {
      severity: 'High',
      reason: 'Repeated database or connectivity failure',
      score: 90,
    }
  }

  if (level === 'ERROR') {
    return {
      severity: 'Medium',
      reason: 'Application error requires investigation',
      score: 72,
    }
  }

  return null
}

function formatDate(value) {
  return value ? formatDateTime(value) : 'Unknown'
}

export default function AnomalyDetectionPage() {
  const [logs, setLogs] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [severity, setSeverity] = useState('All')
  const [application, setApplication] = useState('All')

  const loadLogs = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const response = await authFetch(`${API_BASE}/api/logs`)

      if (!response.ok) {
        throw new Error(`Backend returned HTTP ${response.status}`)
      }

      const result = await response.json()

      const records = Array.isArray(result)
        ? result
        : result.content || result.logs || result.data || []

      setLogs(records)
    } catch (err) {
      setError(err.message || 'Unable to load application logs')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    const initialLoad = window.setTimeout(() => {
      loadLogs()
    }, 0)

    const timer = window.setInterval(() => {
      loadLogs()
    }, 15000)

    return () => {
      window.clearTimeout(initialLoad)
      window.clearInterval(timer)
    }
  }, [loadLogs])

  const anomalies = useMemo(() => {
    return logs
      .map(log => {
        const result = classifyLog(log, logs)
        return result ? { ...log, ...result } : null
      })
      .filter(Boolean)
      .sort(
        (a, b) =>
          (parseBackendDate(b.timestamp)?.getTime() ?? 0) - (parseBackendDate(a.timestamp)?.getTime() ?? 0),
      )
  }, [logs])

  const applications = [
    'All',
    ...new Set(anomalies.map(item => item.application)),
  ]

  const filtered = anomalies.filter(item => {
    const text =
      `${item.application} ${item.message} ${item.id}`.toLowerCase()

    return (
      text.includes(search.toLowerCase()) &&
      (severity === 'All' || item.severity === severity) &&
      (application === 'All' || item.application === application)
    )
  })

  const criticalCount = anomalies.filter(
    item => item.severity === 'Critical',
  ).length

  const highCount = anomalies.filter(
    item => item.severity === 'High',
  ).length

  const mediumCount = anomalies.filter(
    item => item.severity === 'Medium',
  ).length

  const affectedApps = new Set(
    anomalies.map(item => item.application),
  ).size

  const severityStyle = {
    Critical: 'bg-rose-500/15 text-rose-400 border-rose-500/20',
    High: 'bg-orange-500/15 text-orange-400 border-orange-500/20',
    Medium: 'bg-amber-500/15 text-amber-400 border-amber-500/20',
  }

  return (
    <div className="space-y-7 pb-10">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <div className="mb-3 flex items-center gap-2 text-xs font-bold tracking-[0.2em] text-violet-400">
            <Activity size={15} />
            INTELLIGENCE / ANOMALY MONITORING
          </div>

          <h1 className="text-3xl font-bold text-white">
            Anomaly <span className="text-violet-400">Detection</span>
          </h1>

          <p className="mt-2 text-sm text-slate-400">
            Identify unusual application behaviour and investigate suspicious events.
          </p>
        </div>

        <button
          onClick={loadLogs}
          disabled={loading}
          className="flex items-center gap-2 rounded-xl border border-slate-700 bg-slate-900 px-4 py-3 text-sm text-white hover:border-violet-500 disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={loading ? 'animate-spin' : ''}
          />
          Refresh
        </button>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-500/30 bg-rose-500/10 p-4 text-sm text-rose-300">
          Backend connection error: {error}
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {[
          {
            label: 'TOTAL ANOMALIES',
            value: anomalies.length,
            icon: ShieldAlert,
            color: 'text-violet-400',
          },
          {
            label: 'CRITICAL EVENTS',
            value: criticalCount,
            icon: AlertCircle,
            color: 'text-rose-400',
          },
          {
            label: 'HIGH SEVERITY',
            value: highCount,
            icon: AlertTriangle,
            color: 'text-orange-400',
          },
          {
            label: 'AFFECTED APPLICATIONS',
            value: affectedApps,
            icon: Zap,
            color: 'text-cyan-400',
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

      <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
        <div className="rounded-2xl border border-slate-800 bg-slate-900/80 p-6 xl:col-span-2">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="font-semibold text-white">
                Detection Intelligence
              </h2>
              <p className="mt-1 text-xs text-slate-400">
                Analysis based on application log patterns
              </p>
            </div>

            <Activity className="text-violet-400" />
          </div>

          <div className="mt-7 space-y-5">
            {[
              ['Critical', criticalCount, 'bg-rose-500'],
              ['High', highCount, 'bg-orange-500'],
              ['Medium', mediumCount, 'bg-amber-400'],
            ].map(([label, value, color]) => {
              const percentage = anomalies.length
                ? (value / anomalies.length) * 100
                : 0

              return (
                <div key={label}>
                  <div className="mb-2 flex justify-between text-sm">
                    <span className="text-slate-300">{label}</span>
                    <span className="text-white">{value}</span>
                  </div>

                  <div className="h-2 overflow-hidden rounded-full bg-slate-800">
                    <div
                      className={`h-full rounded-full ${color}`}
                      style={{ width: `${percentage}%` }}
                    />
                  </div>
                </div>
              )
            })}
          </div>

          <div className="mt-7 flex items-center gap-3 rounded-xl border border-violet-500/20 bg-violet-500/10 p-4">
            <Zap size={20} className="text-violet-400" />
            <div>
              <p className="text-sm font-medium text-white">
                Rule-based detection engine active
              </p>
              <p className="mt-1 text-xs text-slate-400">
                Critical levels, repeated failures and application errors are being analysed.
              </p>
            </div>
          </div>
        </div>

        <div className="rounded-2xl border border-slate-800 bg-slate-900/80 p-6">
          <h2 className="font-semibold text-white">System Assessment</h2>

          <div className="mt-6 flex items-center gap-3">
            {error ? (
              <AlertCircle className="text-rose-400" />
            ) : (
              <CheckCircle2 className="text-emerald-400" />
            )}

            <div>
              <p className="text-sm font-medium text-white">
                {error ? 'Backend unavailable' : 'Log source connected'}
              </p>
              <p className="text-xs text-slate-400">
                {logs.length} log records retrieved
              </p>
            </div>
          </div>

          <div className="mt-6 border-t border-slate-800 pt-5">
            <div className="flex justify-between text-sm">
              <span className="text-slate-400">Medium severity</span>
              <span className="text-amber-400">{mediumCount}</span>
            </div>

            <div className="mt-4 flex justify-between text-sm">
              <span className="text-slate-400">Last analysis</span>
              <span className="text-slate-300">Automatic</span>
            </div>

            <div className="mt-4 flex justify-between text-sm">
              <span className="text-slate-400">Refresh interval</span>
              <span className="text-cyan-400">15 seconds</span>
            </div>
          </div>

          <div className="mt-6 rounded-xl bg-slate-950/70 p-4">
            <div className="flex items-center gap-2 text-xs text-emerald-400">
              <Clock3 size={14} />
              MONITORING STATUS
            </div>
            <p className="mt-2 text-sm font-semibold text-white">
              {loading
                ? 'Analysing logs...'
                : error
                  ? 'Connection issue'
                  : 'Monitoring active'}
            </p>
          </div>
        </div>
      </div>

      <div className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/80">
        <div className="border-b border-slate-800 p-5">
          <h2 className="font-semibold text-white">
            Detected Anomalies
          </h2>
          <p className="mt-1 text-xs text-slate-400">
            Suspicious events identified from stored application logs.
          </p>

          <div className="mt-5 flex flex-col gap-3 lg:flex-row">
            <div className="flex flex-1 items-center gap-3 rounded-xl border border-slate-700 bg-slate-950/60 px-4">
              <Search size={17} className="text-slate-500" />
              <input
                value={search}
                onChange={event => setSearch(event.target.value)}
                placeholder="Search anomalies, applications or IDs..."
                className="w-full bg-transparent py-3 text-sm text-white outline-none placeholder:text-slate-500"
              />
            </div>

            <select
              value={severity}
              onChange={event => setSeverity(event.target.value)}
              className="rounded-xl border border-slate-700 bg-slate-950 px-4 py-3 text-sm text-white"
            >
              <option>All</option>
              <option>Critical</option>
              <option>High</option>
              <option>Medium</option>
            </select>

            <select
              value={application}
              onChange={event => setApplication(event.target.value)}
              className="rounded-xl border border-slate-700 bg-slate-950 px-4 py-3 text-sm text-white"
            >
              {applications.map(app => (
                <option key={app}>{app}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[850px] text-left text-sm">
            <thead className="border-b border-slate-800 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-4">Severity</th>
                <th className="px-5 py-4">Application</th>
                <th className="px-5 py-4">Detection reason</th>
                <th className="px-5 py-4">Event</th>
                <th className="px-5 py-4">Timestamp</th>
                <th className="px-5 py-4">ID</th>
              </tr>
            </thead>

            <tbody className="divide-y divide-slate-800/80">
              {filtered.map(item => (
                <tr key={item.id} className="hover:bg-white/[0.02]">
                  <td className="px-5 py-4">
                    <span
                      className={`rounded-lg border px-2.5 py-1 text-xs font-bold ${severityStyle[item.severity]}`}
                    >
                      {item.severity}
                    </span>
                  </td>

                  <td className="px-5 py-4 font-medium text-white">
                    {item.application}
                  </td>

                  <td className="px-5 py-4 text-slate-300">
                    {item.reason}
                    <div className="mt-1 text-xs text-slate-500">
                      Score: {item.score}/100
                    </div>
                  </td>

                  <td className="max-w-xs px-5 py-4 text-slate-300">
                    {item.message}
                  </td>

                  <td className="whitespace-nowrap px-5 py-4 text-xs text-slate-400">
                    {formatDate(item.timestamp)}
                  </td>

                  <td className="px-5 py-4 text-slate-400">
                    #{item.id}
                  </td>
                </tr>
              ))}

              {!loading && filtered.length === 0 && (
                <tr>
                  <td
                    colSpan="6"
                    className="px-5 py-12 text-center text-slate-400"
                  >
                    No matching anomalies found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <div className="border-t border-slate-800 px-5 py-4 text-xs text-slate-500">
          Showing {filtered.length} of {anomalies.length} detected events.
        </div>
      </div>
    </div>
  )
}

